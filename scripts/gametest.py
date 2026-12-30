#!/usr/bin/env python3
"""Lightweight cross-platform wrapper for Forge 1.20.1 runGameTestServer.

Saves full Gradle/Minecraft output to a raw log file (default:
run/logs/gametest-wrapper-raw.log) and prints only a compact diagnostic summary
to stdout so AI agents and collaborators can run GameTests without flooding
context windows.
"""
from __future__ import annotations

import argparse
import os
import re
import signal
import subprocess
import sys
import threading
import time
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]
DEFAULT_RAW_LOG = REPO_ROOT / "run" / "logs" / "gametest-wrapper-raw.log"

LOG_LINE_RE = re.compile(
    r"^\[(?:\d{2}:){2}\d{2}\]\s+\[([^\]]+?)/(TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\]\s+\[([^\]]+)\]:\s*(.*)$"
)
NAMESPACES_RE = re.compile(r"Enabled Gametest Namespaces:\s*(.+)")
BATCH_RE = re.compile(r"Running test batch\s+(.+)")
PROGRESS_BAR_RE = re.compile(r"^\[[+xX_.]+\]$")
COMPLETE_RE = re.compile(r"=+\s*(\d+)\s+GAME TESTS COMPLETE\s*=+")
ALL_PASSED_RE = re.compile(r"All\s+(\d+)\s+required tests passed\s*:\s*\)")
REQUIRED_FAILED_RE = re.compile(r"(\d+)\s+required tests failed")
OPTIONAL_FAILED_RE = re.compile(r"There were\s+(\d+)\s+failed optional tests")
JAVAC_ERROR_RE = re.compile(r"(?:\.java:\d+:\s*error:|^error:)")
TEST_FAILED_LINE_RE = re.compile(
    r"(?:^|\s)([a-z0-9_.-]+:[a-z0-9_./-]+|\S+)\s+failed!\s*(.*)",
    re.IGNORECASE,
)
EXCEPTION_LINE_RE = re.compile(
    r"^(?:Caused by:\s+|Exception in thread\s+|\s*(?:[a-zA-Z_$][\w$]*\.)+[A-Z][\w$]*(?:Exception|Error)(?::|\s|$)|[A-Z][\w$]*(?:Exception|Error)(?::|\s|$))"
)

SUSPICIOUS_WARN_KEYWORDS = (
    "astral sorcery",
    "astralsorcery",
    "couldn't parse",
    "parsing error",
    "failed to load",
    "unknown item",
    "unknown block",
    "mixin",
    "loot",
    "recipe",
    "advancement",
    "tag",
    "gametest",
    "structure",
    "corrupt",
    "exception",
    "error",
)


def _append_unique(items: list[str], seen: set[str], value: str) -> None:
    if value not in seen:
        seen.add(value)
        items.append(value)


def _is_benign_warn(logger: str, msg: str) -> bool:
    # Verified against Forge 47.3.0 first-boot output: these fire on healthy runs.
    if "ForgeConfigSpec" in logger:
        return True
    if "ModFileParser" in logger and "is missing mods.toml file" in msg:
        return True
    if "FMLConfig" in logger and "fml.toml is not correct" in msg:
        return True
    if "VanillaPackResourcesBuilder" in logger and "uses unexpected schema" in msg:
        return True
    return False


def _is_benign_error(logger: str, msg: str) -> bool:
    # Missing server.properties on a fresh run/ directory is harmless for GameTestServer.
    return "Settings" in logger and "Failed to load properties from file: server.properties" in msg


def _is_summary_failure_line(msg: str) -> bool:
    lower = msg.lower()
    return (
        "required tests failed" in lower
        or "failed optional tests" in lower
        or "game tests complete" in lower
    )


def _is_failed_test_header(level: str, logger: str, msg: str) -> bool:
    if _is_summary_failure_line(msg):
        return False
    if level in ("ERROR", "FATAL"):
        if "LogTestReporter" in logger:
            return True
        if TEST_FAILED_LINE_RE.search(msg):
            return True
        if "GameTest" in logger and "failed" in msg.lower():
            return True
    elif level == "INFO" and "GameTest" in logger and "failed" in msg.lower():
        return True
    return False


def _trim_stack(lines: list[str], max_lines: int) -> list[str]:
    """Keep Caused by: and Astral Sorcery frames first while preserving original order."""
    if len(lines) <= max_lines:
        return list(lines)

    must_keep: set[int] = set()
    for idx, line in enumerate(lines):
        if "Caused by:" in line or "hellfirepvp.astralsorcery." in line:
            must_keep.add(idx)

    selected: list[int] = sorted(must_keep)[:max_lines]
    selected_set = set(selected)
    if len(selected) < max_lines:
        for idx in range(len(lines)):
            if idx in selected_set:
                continue
            selected.append(idx)
            selected_set.add(idx)
            if len(selected) >= max_lines:
                break

    selected.sort()
    result = [lines[i] for i in selected]
    omitted = len(lines) - len(result)
    if omitted > 0:
        result.append(f"... ({omitted} more stack line(s) in raw_log)")
    return result


def summarize_output(
    raw_text: str,
    exit_code: int,
    duration_sec: float,
    raw_log_display: str,
    *,
    timed_out: bool = False,
    max_stack_lines: int = 12,
    max_errors: int = 15,
    max_warns: int = 10,
) -> tuple[int, str]:
    """Parse Gradle + Forge GameTestServer output into (final_exit_code, compact_summary)."""
    lines = raw_text.splitlines()

    current_level: str | None = None
    suppress_current_entry = False
    active_failed_test: dict[str, object] | None = None
    in_gradle_block = False
    in_gradle_exception = False

    namespaces: list[str] = []
    namespaces_seen: set[str] = set()
    batches: list[str] = []
    batches_seen: set[str] = set()
    progress_bars: list[str] = []
    complete_line: str | None = None
    all_passed_line: str | None = None
    required_failed_line: str | None = None
    optional_failed_line: str | None = None

    failed_tests: list[tuple[str, list[str]]] = []
    javac_errors: list[str] = []
    javac_seen: set[str] = set()
    gradle_failure_lines: list[str] = []
    gradle_causes: list[str] = []
    gradle_causes_seen: set[str] = set()
    runtime_errors: list[str] = []
    runtime_errors_seen: set[str] = set()
    suspicious_warns: list[str] = []
    suspicious_warns_seen: set[str] = set()

    for raw_line in lines:
        line = raw_line.rstrip("\r\n")
        stripped = line.strip()

        m = LOG_LINE_RE.match(line)
        if m:
            active_failed_test = None
            in_gradle_block = False
            in_gradle_exception = False

            _thread, level, logger, msg = m.groups()
            current_level = level
            suppress_current_entry = False

            ns_m = NAMESPACES_RE.search(msg)
            if ns_m:
                _append_unique(namespaces, namespaces_seen, f"Enabled Gametest Namespaces: {ns_m.group(1)}")

            batch_m = BATCH_RE.search(msg)
            if batch_m:
                _append_unique(batches, batches_seen, f"Running test batch {batch_m.group(1)}")

            if PROGRESS_BAR_RE.match(msg.strip()):
                progress_bars.append(msg.strip())

            if COMPLETE_RE.search(msg):
                complete_line = msg.strip()

            if ALL_PASSED_RE.search(msg):
                all_passed_line = msg.strip()

            if REQUIRED_FAILED_RE.search(msg):
                required_failed_line = msg.strip()

            if OPTIONAL_FAILED_RE.search(msg):
                optional_failed_line = msg.strip()

            if _is_failed_test_header(level, logger, msg):
                stack: list[str] = []
                failed_tests.append((stripped, stack))
                active_failed_test = {"header": stripped, "stack": stack}
                continue

            if level in ("ERROR", "FATAL"):
                if _is_benign_error(logger, msg):
                    suppress_current_entry = True
                else:
                    _append_unique(runtime_errors, runtime_errors_seen, stripped)
            elif level == "WARN" and not _is_benign_warn(logger, msg):
                haystack = f"{logger} {msg}".lower()
                if any(kw in haystack for kw in SUSPICIOUS_WARN_KEYWORDS):
                    _append_unique(suspicious_warns, suspicious_warns_seen, stripped)
            continue

        # Non-Forge-formatted lines (Gradle output, javac output, stack traces).
        if JAVAC_ERROR_RE.search(stripped):
            _append_unique(javac_errors, javac_seen, stripped)

        if stripped.startswith("FAILURE:"):
            active_failed_test = None
            in_gradle_block = True
            in_gradle_exception = False
            gradle_failure_lines.append(stripped)
            continue

        if in_gradle_block:
            if stripped.startswith("* Try:") or stripped.startswith("Deprecated Gradle features"):
                in_gradle_block = False
            elif stripped.startswith("* Exception is:"):
                in_gradle_block = False
                in_gradle_exception = True
            elif stripped.startswith("BUILD FAILED"):
                in_gradle_block = False
            elif stripped:
                gradle_failure_lines.append(line)
            continue

        if in_gradle_exception:
            if stripped.startswith("BUILD FAILED") or stripped.startswith("Deprecated Gradle features"):
                in_gradle_exception = False
            elif stripped.startswith("Caused by:"):
                _append_unique(gradle_causes, gradle_causes_seen, stripped)
            continue

        if active_failed_test is not None:
            if (
                not stripped
                or stripped.startswith("> Task ")
                or stripped.startswith("BUILD ")
                or stripped.startswith("FAILURE:")
            ):
                active_failed_test = None
            else:
                stack_list = active_failed_test["stack"]
                assert isinstance(stack_list, list)
                stack_list.append(line)
            continue

        # Ignore continuation exceptions belonging to DEBUG/TRACE logs (e.g. Netty probes)
        # or explicitly suppressed benign errors (e.g. missing server.properties).
        if not suppress_current_entry and current_level not in ("DEBUG", "TRACE"):
            if EXCEPTION_LINE_RE.search(line) and stripped:
                _append_unique(runtime_errors, runtime_errors_seen, stripped)

    has_gametest_result = bool(complete_line or all_passed_line or required_failed_line)
    notes: list[str] = []

    if timed_out:
        status = "TIMEOUT"
        final_exit = 124
    elif (":compileJava FAILED" in raw_text or javac_errors) and not has_gametest_result:
        status = "COMPILE_FAIL"
        final_exit = exit_code if exit_code != 0 else 1
    elif exit_code != 0 or required_failed_line is not None or failed_tests:
        status = "FAIL"
        final_exit = exit_code if exit_code != 0 else 1
    elif all_passed_line is None:
        # Fail-closed: exit 0 without Forge's completion marker must not be reported green.
        status = "FAIL"
        final_exit = 1
        notes.append(
            "Missing GameTest completion marker ('All N required tests passed') despite exit=0 (fail-closed)."
        )
    else:
        status = "PASS"
        final_exit = 0

    out: list[str] = [
        f"[gametest] status={status} exit={final_exit} duration={duration_sec:.1f}s raw_log={raw_log_display}"
    ]

    out.extend(namespaces)
    out.extend(batches)
    out.extend(progress_bars[-3:])
    if complete_line:
        out.append(complete_line)
    if all_passed_line:
        out.append(all_passed_line)
    if required_failed_line:
        out.append(required_failed_line)
    if optional_failed_line:
        out.append(optional_failed_line)
    out.extend(notes)

    if status == "COMPILE_FAIL" or (
        status == "FAIL" and not has_gametest_result and (gradle_failure_lines or javac_errors)
    ):
        out.append("[COMPILE / GRADLE FAILURE]")
        for err in javac_errors[:max_errors]:
            out.append(f"  {err}")
        if len(javac_errors) > max_errors:
            out.append(f"  (+{len(javac_errors) - max_errors} more compile error(s) in raw_log)")
        for gline in gradle_failure_lines[:20]:
            out.append(f"  {gline}")
        for cause in gradle_causes[:5]:
            out.append(f"  {cause}")

    if failed_tests:
        out.append(f"[FAILED TESTS ({len(failed_tests)})]")
        for header, stack in failed_tests:
            out.append(f"  - {header}")
            for sline in _trim_stack(stack, max_stack_lines):
                out.append(f"    {sline}")

    if runtime_errors:
        out.append(f"[RUNTIME ERRORS ({len(runtime_errors)})]")
        for err in runtime_errors[:max_errors]:
            out.append(f"  - {err}")
        if len(runtime_errors) > max_errors:
            out.append(f"  (+{len(runtime_errors) - max_errors} more in raw_log)")

    if suspicious_warns:
        out.append(f"[SUSPICIOUS WARNS ({len(suspicious_warns)})]")
        for warn in suspicious_warns[:max_warns]:
            out.append(f"  - {warn}")
        if len(suspicious_warns) > max_warns:
            out.append(f"  (+{len(suspicious_warns) - max_warns} more in raw_log)")

    return final_exit, "\n".join(out)


def _display_path(path: Path) -> str:
    try:
        return path.resolve().relative_to(REPO_ROOT).as_posix()
    except ValueError:
        return str(path)


def _terminate_process_tree(proc: subprocess.Popen[str]) -> None:
    if proc.poll() is not None:
        return
    if os.name == "nt":
        subprocess.run(
            ["taskkill", "/F", "/T", "/PID", str(proc.pid)],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
            check=False,
        )
    else:
        try:
            os.killpg(os.getpgid(proc.pid), signal.SIGKILL)
        except ProcessLookupError:
            return
    try:
        proc.wait(timeout=10)
    except subprocess.TimeoutExpired:
        proc.kill()
        proc.wait()


def run_gametest(args: argparse.Namespace) -> int:
    raw_log = Path(args.raw_log)
    if not raw_log.is_absolute():
        raw_log = REPO_ROOT / raw_log
    raw_log.parent.mkdir(parents=True, exist_ok=True)

    if os.name == "nt":
        cmd = ["cmd", "/c", str(REPO_ROOT / "gradlew.bat")]
    else:
        cmd = [str(REPO_ROOT / "gradlew")]

    cmd.extend(["runGameTestServer", "--console=plain"])
    if not args.verbose_gradle:
        cmd.extend(["-PgametestLogLevel=info", "-PgametestLogMarkers="])

    popen_kwargs: dict[str, object] = {
        "cwd": str(REPO_ROOT),
        "stdout": subprocess.PIPE,
        "stderr": subprocess.STDOUT,
        "text": True,
        "encoding": "utf-8",
        "errors": "replace",
    }
    if os.name != "nt":
        popen_kwargs["start_new_session"] = True

    start = time.monotonic()
    timed_out = False
    captured: list[str] = []

    with raw_log.open("w", encoding="utf-8", errors="replace") as log_file:
        proc = subprocess.Popen(cmd, **popen_kwargs)  # type: ignore[arg-type]

        def _drain_stdout() -> None:
            assert proc.stdout is not None
            for chunk in proc.stdout:
                captured.append(chunk)
                log_file.write(chunk)

        # Drain stdout on a background thread so wait(timeout=...) enforces timeout
        # even if the Minecraft JVM hangs without emitting any lines.
        reader = threading.Thread(target=_drain_stdout, daemon=True)
        reader.start()

        try:
            exit_code = proc.wait(timeout=args.timeout)
        except subprocess.TimeoutExpired:
            timed_out = True
            _terminate_process_tree(proc)
            exit_code = 124
            marker = f"\n[gametest] TIMEOUT after {args.timeout}s — terminated process tree\n"
            captured.append(marker)
            log_file.write(marker)
        finally:
            reader.join(timeout=5)
            log_file.flush()

    duration_sec = time.monotonic() - start
    final_exit, summary = summarize_output(
        "".join(captured),
        exit_code,
        duration_sec,
        _display_path(raw_log),
        timed_out=timed_out,
        max_stack_lines=args.max_stack_lines,
        max_errors=args.max_errors,
        max_warns=args.max_warns,
    )

    encoding = sys.stdout.encoding or "utf-8"
    sys.stdout.write(
        (summary + "\n").encode(encoding, errors="replace").decode(encoding, errors="replace")
    )
    sys.stdout.flush()
    return final_exit


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        description="Run Forge runGameTestServer with compact, token-efficient diagnostics."
    )
    parser.add_argument(
        "--raw-log",
        default=str(DEFAULT_RAW_LOG),
        help="Path to write full raw output (default: run/logs/gametest-wrapper-raw.log).",
    )
    parser.add_argument(
        "--timeout",
        type=int,
        default=300,
        help="Timeout in seconds before killing the Gradle/Minecraft process tree (default: 300).",
    )
    parser.add_argument(
        "--verbose-gradle",
        action="store_true",
        help="Keep default debug/REGISTRIES Forge console logging (still summarized on stdout).",
    )
    parser.add_argument(
        "--max-stack-lines",
        type=int,
        default=12,
        help="Maximum stack trace lines printed per failed GameTest (default: 12).",
    )
    parser.add_argument(
        "--max-errors",
        type=int,
        default=15,
        help="Maximum deduplicated runtime/compile error lines printed (default: 15).",
    )
    parser.add_argument(
        "--max-warns",
        type=int,
        default=10,
        help="Maximum deduplicated suspicious warning lines printed (default: 10).",
    )
    return parser


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        try:
            sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except Exception:
            pass
    args = build_parser().parse_args()
    return run_gametest(args)


if __name__ == "__main__":
    sys.exit(main())
