#!/system/bin/sh
# Runs when you tap Action on the plugin card. GrimFox starts it from the plugin's folder
# with system/bin first in PATH and GRIMFOX_PLUGIN set; the output appears on screen.

MODDIR=$(cd "${0%/*}" && pwd)
. "$MODDIR/common/lib.sh"

report_begin action
dump_env

section "action"
check "GRIMFOX_PLUGIN is the plugin id" [ "$GRIMFOX_PLUGIN" = "$PLUGIN_ID" ]
check "working directory is the plugin folder" [ "$(pwd)" = "$MODDIR" ]
check "system/bin is first in PATH" [ "${PATH%%:*}" = "$MODDIR/system/bin" ]

section "system/bin and system.prop"
check "grimfoxtest resolves" command -v grimfoxtest
info "grimfoxtest ping" "$(grimfoxtest ping)"
check "grimfoxtest is also linked in GRIMFOXXBIN" [ -L "$GRIMFOXXBIN/grimfoxtest" ]
check "system.prop applied (debug.grimfox.test_function=loaded)" \
  [ "$(getprop debug.grimfox.test_function)" = loaded ]

section "boot stages"
check "post-fs-data.sh ran" [ -f "$RUN_DIR/post-fs-data.stamp" ]
check "service.sh ran" [ -f "$REPORT_DIR/service.txt" ]
check "post-fs-data log exists" [ -f "$GRIMFOXDIR/logs/$PLUGIN_ID.post-fs-data.log" ]
if [ -f "$RUN_DIR/heartbeat" ]; then
  info "heartbeat age (written every 10s)" "$(( $(date +%s) - $(cat "$RUN_DIR/heartbeat") ))s"
fi

section "process lifecycle"
info "heartbeat daemon (expected: alive, marked)" "$(pid_state heartbeat)"
info "clean-env child (expected: alive, no marker)" "$(pid_state clean-env)"
info "install-time daemon (expected: gone after re-ignite)" "$(pid_state install-daemon)"
info "WebUI daemon (expected: alive if started from the WebUI)" "$(pid_state webui-daemon)"
info "WebUI background job, no setsid (expected: alive if started from the WebUI)" "$(pid_state webui-bg)"
say "processes carrying GRIMFOX_PLUGIN=$PLUGIN_ID:"
marked_processes | while read -r line; do say "  $line"; done

section "server settings"
check "TMPDIR exists" [ -d "$TMPDIR" ]
# Which build is deployed: the installer that keeps cache/ uses cache/install, and the server
# that creates cache/ at start is newer than the one that didn't.
info "cache/ listing" "$(ls -ld "$GRIMFOXDIR/cache" "$GRIMFOXDIR/cache/install" 2>&1 | tr '\n' ';')"
info "installer keeps TMPDIR (functions.sh uses cache/install)" \
  "$(grep -q 'TMPDIR="$TMPDIR/install"' "$GRIMFOXBIN/functions.sh" 2>/dev/null && echo yes || echo 'no: old functions.sh')"
info "server uptime" "$(ps -o etime= -p "$(pidof grimfox_server 2>/dev/null | cut -d' ' -f1)" 2>/dev/null | tr -d ' ')"
check "TMPDIR is writable" sh -c ': > "$1/.probe" && rm "$1/.probe"' probe "$TMPDIR"
info "Stop plugins with the server" \
  "$([ -f "$GRIMFOXDIR/grimfox_stop_plugins_with_server" ] && echo on || echo off)"
info "AX-Permission Intercept (Shizuku)" \
  "$([ -f "$GRIMFOXDIR/ax_perm_companion" ] && echo on || echo off)"
info "busybox" "$(busybox 2>&1 | head -n 1)"
info "logs/" "$(ls "$GRIMFOXDIR/logs" 2>/dev/null | tr '\n' ' ')"

section "failures in all reports"
grep -h '^\[FAIL\]' "$REPORT_DIR"/*.txt 2>/dev/null || say "none"
