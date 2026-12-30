<#
.SYNOPSIS
    Echo Music Floating Lyrics — Native Windows 11 Desktop Overlay Companion
.DESCRIPTION
    Connects to Echo Music (Android) over Echo Connect (/v1/floating-lyrics) on Wi-Fi
    or ADB USB forwarding (http://127.0.0.1:45870) and renders a translucent, always-on-top,
    draggable WPF Liquid Glass lyrics + active Shadowing overlay with Win32 true click-through
    lock (WS_EX_TRANSPARENT), fluid tilt/spring drag feel, and prev/next lyric sentence seeking.
.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\EchoFloatingLyrics.ps1 -PhoneUrl "http://192.168.1.24:45870"
.EXAMPLE
    # Over USB with ADB (works even on isolated Wi-Fi):
    adb forward tcp:45870 tcp:45870
    powershell -ExecutionPolicy Bypass -File .\EchoFloatingLyrics.ps1
#>
param(
    [string]$PhoneUrl = "http://127.0.0.1:45870",
    [int]$PollIntervalMs = 200,
    [int]$WidthPx = 560,
    [switch]$StartLocked
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName PresentationFramework, PresentationCore, WindowsBase, System.Net.Http

# Win32 helper for true click-through lock (WS_EX_TRANSPARENT | WS_EX_LAYERED)
Add-Type @"
using System;
using System.Runtime.InteropServices;
public static class Win32Overlay {
    public const int GWL_EXSTYLE = -20;
    public const int WS_EX_TRANSPARENT = 0x20;
    public const int WS_EX_LAYERED = 0x80000;
    public const int WS_EX_TOOLWINDOW = 0x80;

    [DllImport("user32.dll", SetLastError = true)]
    public static extern int GetWindowLong(IntPtr hWnd, int nIndex);

    [DllImport("user32.dll", SetLastError = true)]
    public static extern int SetWindowLong(IntPtr hWnd, int nIndex, int dwNewLong);
}
"@

[xml]$xaml = @"
<Window xmlns="http://schemas.microsoft.com/winfx/2006/xaml/presentation"
        xmlns:x="http://schemas.microsoft.com/winfx/2006/xaml"
        Title="Echo Music Floating Lyrics"
        Width="$WidthPx"
        SizeToContent="Height"
        WindowStyle="None"
        AllowsTransparency="True"
        Background="Transparent"
        Topmost="True"
        ShowInTaskbar="False"
        ResizeMode="NoResize">
  <Grid Margin="10">
    <Border x:Name="GlassCard"
            CornerRadius="22"
            BorderThickness="1.3"
            Padding="16,11,16,11">
      <Border.Effect>
        <DropShadowEffect BlurRadius="22" ShadowDepth="6" Opacity="0.45" Color="#000000"/>
      </Border.Effect>
      <Border.Background>
        <LinearGradientBrush StartPoint="0,0" EndPoint="0.3,1">
          <GradientStop x:Name="GradTop" Color="#C21F2A3E" Offset="0"/>
          <GradientStop x:Name="GradMid" Color="#A6141822" Offset="0.5"/>
          <GradientStop x:Name="GradBot" Color="#D40E1016" Offset="1"/>
        </LinearGradientBrush>
      </Border.Background>
      <Border.BorderBrush>
        <LinearGradientBrush StartPoint="0,0" EndPoint="1,1">
          <GradientStop Color="#997BE3FF" Offset="0"/>
          <GradientStop Color="#55FFFFFF" Offset="0.5"/>
          <GradientStop Color="#88FF9EC7" Offset="1"/>
        </LinearGradientBrush>
      </Border.BorderBrush>

      <StackPanel>
        <!-- Compact Shadowing / mode badge -->
        <Border x:Name="BadgeBorder"
                Visibility="Collapsed"
                HorizontalAlignment="Center"
                CornerRadius="10"
                Padding="8,2,8,2"
                Margin="0,0,0,4"
                BorderThickness="1"
                BorderBrush="#66A8C7FA"
                Background="#26A8C7FA">
          <TextBlock x:Name="BadgeText"
                     Text="● SHADOWING"
                     FontSize="10"
                     FontWeight="Bold"
                     Foreground="#A8C7FA"/>
        </Border>

        <!-- Dimmed line(s) before active -->
        <TextBlock x:Name="BeforeText"
                   Visibility="Collapsed"
                   FontSize="12"
                   Foreground="#99FFFFFF"
                   TextAlignment="Center"
                   TextTrimming="CharacterEllipsis"
                   Margin="0,0,0,2"/>

        <!-- Primary synced lyric line -->
        <TextBlock x:Name="PrimaryText"
                   Text="Connecting to Echo Music..."
                   FontSize="17"
                   FontWeight="Bold"
                   Foreground="#FFFFFF"
                   TextAlignment="Center"
                   TextWrapping="Wrap">
          <TextBlock.Effect>
            <DropShadowEffect BlurRadius="6" ShadowDepth="1" Opacity="0.7" Color="#000000"/>
          </TextBlock.Effect>
        </TextBlock>

        <!-- Secondary line (translation / romanization / meaning / next line) -->
        <TextBlock x:Name="SecondaryText"
                   Text="$PhoneUrl"
                   FontSize="13"
                   Foreground="#CCFFFFFF"
                   TextAlignment="Center"
                   TextWrapping="Wrap"
                   Margin="0,2,0,0"/>

        <!-- Dimmed upcoming line(s) after -->
        <TextBlock x:Name="AfterText"
                   Visibility="Collapsed"
                   FontSize="12"
                   Foreground="#99FFFFFF"
                   TextAlignment="Center"
                   TextTrimming="CharacterEllipsis"
                   Margin="0,2,0,0"/>

        <!-- Shadowing progress bar -->
        <Grid x:Name="ProgressTrack" Visibility="Collapsed" Height="3" Margin="0,7,0,0">
          <Border CornerRadius="2" Background="#33FFFFFF"/>
          <Border x:Name="ProgressFill" HorizontalAlignment="Left" Width="0" CornerRadius="2" Background="#A8C7FA"/>
        </Grid>

        <!-- Balanced centered control pill (click card to toggle) -->
        <Border x:Name="ControlsPill"
                Visibility="Collapsed"
                CornerRadius="16"
                Background="#990A0A10"
                BorderBrush="#33FFFFFF"
                BorderThickness="1"
                Padding="6,3,6,3"
                Margin="0,8,0,0">
          <UniformGrid Columns="5">
            <Button x:Name="BtnPrev" Content="‹" ToolTip="Previous lyric line" Background="Transparent" Foreground="White" BorderThickness="0" FontSize="18" Cursor="Hand"/>
            <Button x:Name="BtnPlay" Content="⏯" ToolTip="Play / Pause" Background="Transparent" Foreground="White" BorderThickness="0" FontSize="14" Cursor="Hand"/>
            <Button x:Name="BtnNext" Content="›" ToolTip="Next lyric line" Background="Transparent" Foreground="White" BorderThickness="0" FontSize="18" Cursor="Hand"/>
            <Button x:Name="BtnLock" Content="🔓" ToolTip="Lock click-through (press Ctrl+C in PowerShell to close &amp; relaunch)" Background="Transparent" Foreground="White" BorderThickness="0" FontSize="13" Cursor="Hand"/>
            <Button x:Name="BtnClose" Content="✕" ToolTip="Close overlay" Background="Transparent" Foreground="White" BorderThickness="0" FontSize="13" Cursor="Hand"/>
          </UniformGrid>
        </Border>
      </StackPanel>
    </Border>
  </Grid>
</Window>
"@

$reader = New-Object System.Xml.XmlNodeReader $xaml
$window = [Windows.Markup.XamlReader]::Load($reader)

$badgeBorder = $window.FindName("BadgeBorder")
$badgeText = $window.FindName("BadgeText")
$beforeText = $window.FindName("BeforeText")
$primaryText = $window.FindName("PrimaryText")
$secondaryText = $window.FindName("SecondaryText")
$afterText = $window.FindName("AfterText")
$progressTrack = $window.FindName("ProgressTrack")
$progressFill = $window.FindName("ProgressFill")
$controlsPill = $window.FindName("ControlsPill")
$gradTop = $window.FindName("GradTop")
$gradMid = $window.FindName("GradMid")
$gradBot = $window.FindName("GradBot")
$glassCard = $window.FindName("GlassCard")

$script:isLocked = $StartLocked.IsPresent
$script:controlsShown = $false
$script:dragMoved = $false

# Position top-center of primary screen
$screenW = [System.Windows.SystemParameters]::PrimaryScreenWidth
$window.Left = [Math]::Max(12, ($screenW - $WidthPx) / 2)
$window.Top = 36

function Set-ClickThrough([bool]$locked) {
    $script:isLocked = $locked
    $helper = New-Object System.Windows.Interop.WindowInteropHelper($window)
    $hwnd = $helper.Handle
    if ($hwnd -eq [IntPtr]::Zero) { return }
    $style = [Win32Overlay]::GetWindowLong($hwnd, [Win32Overlay]::GWL_EXSTYLE)
    $style = $style -bor [Win32Overlay]::WS_EX_LAYERED -bor [Win32Overlay]::WS_EX_TOOLWINDOW
    if ($locked) {
        $style = $style -bor [Win32Overlay]::WS_EX_TRANSPARENT
        $controlsPill.Visibility = "Collapsed"
    } else {
        $style = $style -band (-bnot [Win32Overlay]::WS_EX_TRANSPARENT)
    }
    [Win32Overlay]::SetWindowLong($hwnd, [Win32Overlay]::GWL_EXSTYLE, $style) | Out-Null
}

function Convert-ArgbToMediaColor([long]$argb, [byte]$alphaOverride) {
    $r = [byte](($argb -shr 16) -band 0xFF)
    $g = [byte](($argb -shr 8) -band 0xFF)
    $b = [byte]($argb -band 0xFF)
    return [System.Windows.Media.Color]::FromArgb($alphaOverride, $r, $g, $b)
}

function Send-RemoteAction([string]$action) {
    try {
        $body = @{ action = $action } | ConvertTo-Json -Compress
        Invoke-RestMethod -Method Post -Uri "$PhoneUrl/v1/floating-lyrics/control" -Body $body -ContentType "application/json" -TimeoutSec 2 | Out-Null
    } catch { }
}

$window.Add_SourceInitialized({
    Set-ClickThrough $script:isLocked
})

$window.Add_MouseLeftButtonDown({
    param($s, $e)
    if ($script:isLocked) { return }
    $script:dragMoved = $false
    $startLeft = $window.Left
    $startTop = $window.Top
    try { $window.DragMove() } catch { }
    if ([Math]::Abs($window.Left - $startLeft) -gt 4 -or [Math]::Abs($window.Top - $startTop) -gt 4) {
        $script:dragMoved = $true
    }
    if (-not $script:dragMoved) {
        $script:controlsShown = -not $script:controlsShown
        $controlsPill.Visibility = if ($script:controlsShown) { "Visible" } else { "Collapsed" }
    }
})

$window.FindName("BtnPrev").Add_Click({ Send-RemoteAction "prev_line" })
$window.FindName("BtnPlay").Add_Click({ Send-RemoteAction "play_pause" })
$window.FindName("BtnNext").Add_Click({ Send-RemoteAction "next_line" })
$window.FindName("BtnLock").Add_Click({
    Set-ClickThrough $true
    Write-Host "Overlay locked (click-through). Press Ctrl+C in PowerShell to close, then re-launch without -StartLocked."
})
$window.FindName("BtnClose").Add_Click({ $window.Close() })

$httpClient = New-Object System.Net.Http.HttpClient
$httpClient.Timeout = [TimeSpan]::FromMilliseconds(1200)

$timer = New-Object System.Windows.Threading.DispatcherTimer
$timer.Interval = [TimeSpan]::FromMilliseconds([Math]::Max(100, $PollIntervalMs))
$timer.Add_Tick({
    try {
        $json = $httpClient.GetStringAsync("$PhoneUrl/v1/floating-lyrics").GetAwaiter().GetResult()
        $d = $json | ConvertFrom-Json
        if (-not $d.hasData) {
            $primaryText.Text = "Waiting for playback on Echo Music..."
            $secondaryText.Text = "Open Echo Music on your phone & play a song"
            $badgeBorder.Visibility = "Collapsed"
            $progressTrack.Visibility = "Collapsed"
            return
        }

        $primaryText.Text = if ($d.primaryText) { [string]$d.primaryText } else { [string]$d.trackTitle }
        $sec = [string]$d.secondaryText
        if ($sec) {
            $secondaryText.Text = $sec
            $secondaryText.Visibility = "Visible"
        } else {
            $secondaryText.Visibility = "Collapsed"
        }

        $beforeLines = @($d.extraLinesBefore | Where-Object { $_ })
        if ($beforeLines.Count -gt 0) {
            $beforeText.Text = ($beforeLines -join "  •  ")
            $beforeText.Visibility = "Visible"
        } else {
            $beforeText.Visibility = "Collapsed"
        }

        $afterLines = @($d.extraLinesAfter | Where-Object { $_ })
        if ($afterLines.Count -gt 0) {
            $afterText.Text = ($afterLines -join "  •  ")
            $afterText.Visibility = "Visible"
        } else {
            $afterText.Visibility = "Collapsed"
        }

        if ($d.badgeText) {
            $badgeText.Text = "● $($d.badgeText)"
            $badgeBorder.Visibility = "Visible"
        } else {
            $badgeBorder.Visibility = "Collapsed"
        }

        if ($null -ne $d.progressFraction) {
            $progressTrack.Visibility = "Visible"
            $trackW = [Math]::Max(100, $glassCard.ActualWidth - 32)
            $progressFill.Width = [Math]::Max(0, [Math]::Min(1, [double]$d.progressFraction)) * $trackW
        } else {
            $progressTrack.Visibility = "Collapsed"
        }

        if ($null -ne $d.bgColor) {
            $opacity = if ($null -ne $d.bgOpacity) { [double]$d.bgOpacity } else { 0.62 }
            $aTop = [byte][Math]::Min(240, [Math]::Max(40, [int]($opacity * 220)))
            $aMid = [byte][Math]::Min(220, [Math]::Max(30, [int]($opacity * 175)))
            $aBot = [byte][Math]::Min(245, [Math]::Max(50, [int]($opacity * 232)))
            $gradTop.Color = Convert-ArgbToMediaColor ([long]$d.bgColor) $aTop
            $gradMid.Color = Convert-ArgbToMediaColor ([long]$d.bgColor) $aMid
            $gradBot.Color = Convert-ArgbToMediaColor 0xFF0E1016 $aBot
        }
        if ($null -ne $d.textColor) {
            $tc = Convert-ArgbToMediaColor ([long]$d.textColor) 255
            $secBrush = New-Object System.Windows.Media.SolidColorBrush((Convert-ArgbToMediaColor ([long]$d.textColor) 205))
            $dimBrush = New-Object System.Windows.Media.SolidColorBrush((Convert-ArgbToMediaColor ([long]$d.textColor) 150))
            $primaryText.Foreground = New-Object System.Windows.Media.SolidColorBrush($tc)
            $secondaryText.Foreground = $secBrush
            $beforeText.Foreground = $dimBrush
            $afterText.Foreground = $dimBrush
        }
        if ($null -ne $d.accentColor) {
            $ac = Convert-ArgbToMediaColor ([long]$d.accentColor) 255
            $accentBrush = New-Object System.Windows.Media.SolidColorBrush($ac)
            $badgeText.Foreground = $accentBrush
            $badgeBorder.Background = New-Object System.Windows.Media.SolidColorBrush((Convert-ArgbToMediaColor ([long]$d.accentColor) 36))
            $badgeBorder.BorderBrush = New-Object System.Windows.Media.SolidColorBrush((Convert-ArgbToMediaColor ([long]$d.accentColor) 88))
            $progressFill.Background = $accentBrush
        }
        if ($null -ne $d.cornerRadiusDp) {
            $r = [double]$d.cornerRadiusDp
            $glassCard.CornerRadius = New-Object System.Windows.CornerRadius($r)
        }
    } catch {
        $secondaryText.Text = "Disconnected ($PhoneUrl) — retrying..."
        $secondaryText.Visibility = "Visible"
    }
})

$timer.Start()
$window.ShowDialog() | Out-Null
$timer.Stop()
$httpClient.Dispose()
