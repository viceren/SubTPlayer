$script:Adb = 'D:\adb\adb.exe'
$script:Serial = 'AG9L026311005450'

function Invoke-Adb {
    & $script:Adb -s $script:Serial @args
}

function Get-UiNodes {
    Invoke-Adb shell uiautomator dump /sdcard/neo_audit_ui.xml | Out-Null
    $local = Join-Path $PSScriptRoot 'ui_dump.xml'
    Invoke-Adb pull /sdcard/neo_audit_ui.xml $local | Out-Null
    [xml]$doc = Get-Content -LiteralPath $local -Raw -Encoding UTF8
    $nodes = New-Object System.Collections.Generic.List[object]
    foreach ($node in $doc.SelectNodes('//node')) {
        if ($node.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
            $x1 = [int]$Matches[1]; $y1 = [int]$Matches[2]
            $x2 = [int]$Matches[3]; $y2 = [int]$Matches[4]
            $nodes.Add([pscustomobject]@{
                Text = $node.text
                Desc = $node.'content-desc'
                Clickable = $node.clickable -eq 'true'
                X1 = $x1; Y1 = $y1; X2 = $x2; Y2 = $y2
                CX = [int](($x1 + $x2) / 2); CY = [int](($y1 + $y2) / 2)
                W = ($x2 - $x1); H = ($y2 - $y1)
            })
        }
    }
    return $nodes
}

function Tap-Node([string]$TextPattern, [switch]$Desc) {
    $nodes = Get-UiNodes
    $match = $nodes | Where-Object {
        $val = if ($Desc) { $_.Desc } else { $_.Text }
        $val -and ($val -match $TextPattern)
    } | Select-Object -First 1
    if (-not $match) { throw "Node not found for pattern: $TextPattern (desc=$Desc)" }
    Invoke-Adb shell input tap $match.CX $match.CY | Out-Null
    Start-Sleep -Milliseconds 900
    return $match
}

function Save-Screen([string]$Name) {
    $local = Join-Path $PSScriptRoot "$Name.png"
    Invoke-Adb shell screencap -p /sdcard/neo_audit_screen.png | Out-Null
    Invoke-Adb pull /sdcard/neo_audit_screen.png $local | Out-Null
}

function Test-UiBounds([string]$Label, [int]$ScreenWidthPx) {
    $nodes = Get-UiNodes
    $overflow = $nodes | Where-Object { $_.X2 -gt ($ScreenWidthPx + 4) -or $_.X1 -lt -4 } |
        Select-Object -First 12 Text, Desc, X1, X2, W
    $tiny = $nodes | Where-Object { ($_.Text -or $_.Desc) -and $_.W -lt 24 } |
        Select-Object -First 12 Text, Desc, W
    Write-Host "[$Label] screen=${ScreenWidthPx}px overflow=$($overflow.Count) tiny=$($tiny.Count)"
    if ($overflow) { $overflow | Format-Table -AutoSize | Out-String | Write-Host }
    if ($tiny) { $tiny | Format-Table -AutoSize | Out-String | Write-Host }
}
