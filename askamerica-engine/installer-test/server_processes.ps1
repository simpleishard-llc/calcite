# Copyright (c) 2026 Kenneth Stott
#
# This source code is licensed under the Business Source License 1.1
# found in the LICENSE-BSL.txt file in the root directory of this source tree.
#
# NOTICE: Use of this software for training artificial intelligence or
# machine learning models is strictly prohibited without explicit written
# permission from the copyright holder.

# Dot-sourced by the steps of the installer test that start the unpacked server bundle.
# Reads SERVER_ROOT (where the bundle is) and ASKAMERICA_EXE (the installed launcher).

# The bundle's processes: an executable under SERVER_ROOT, or a command line naming it. The
# second is the cmd.exe running the bundle's .bat, which starts the bundle's own executables
# a moment later and has no path under SERVER_ROOT itself.
function Get-ServerProcess {
    if (-not $env:SERVER_ROOT) { throw "SERVER_ROOT is not set" }
    Get-CimInstance Win32_Process | Where-Object {
        ($_.ExecutablePath -and $_.ExecutablePath.StartsWith($env:SERVER_ROOT, [System.StringComparison]::OrdinalIgnoreCase)) -or
        ($_.CommandLine -and $_.CommandLine.IndexOf($env:SERVER_ROOT, [System.StringComparison]::OrdinalIgnoreCase) -ge 0)
    }
}

function Format-ServerProcess($processes) {
    ($processes | ForEach-Object { "pid $($_.ProcessId) (parent $($_.ParentProcessId), started $($_.CreationDate)): $($_.CommandLine)" }) -join "`n"
}

# Stops the installed MCP processes, which can spawn a server, and every process of the
# bundle, until none has been seen for 5 seconds. Fails if that takes more than 60 seconds.
function Stop-TestProcesses {
    if (-not $env:ASKAMERICA_EXE) { throw "ASKAMERICA_EXE is not set" }
    $install = (Split-Path -Parent $env:ASKAMERICA_EXE) + '\'
    $deadline = (Get-Date).AddSeconds(60)
    $quietSince = $null
    while ($true) {
        $mcp = @(Get-CimInstance Win32_Process | Where-Object { $_.ExecutablePath -and $_.ExecutablePath.StartsWith($install, [System.StringComparison]::OrdinalIgnoreCase) })
        $left = $mcp + @(Get-ServerProcess)
        if ($left.Count -gt 0) {
            $quietSince = $null
            if ((Get-Date) -gt $deadline) { throw "processes of the test are still running after 60s:`n$(Format-ServerProcess $left)" }
            # A process may exit between the listing and the stop; the next listing is the check.
            $left | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
        } elseif (-not $quietSince) {
            $quietSince = Get-Date
        } elseif (((Get-Date) - $quietSince).TotalSeconds -ge 5) {
            return
        }
        Start-Sleep -Milliseconds 500
    }
}
