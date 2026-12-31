$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$resourcesRoot = Join-Path (Split-Path $PSScriptRoot -Parent) 'res'
$densities = [ordered]@{ 'mdpi' = 48; 'hdpi' = 72; 'xhdpi' = 96; 'xxhdpi' = 144 }
$brandColor = [System.Drawing.Color]::FromArgb(255, 200, 61)
$noteColor = [System.Drawing.Color]::FromArgb(26, 20, 0)

function Add-RoundedSquare($graphics, [int]$size) {
    $inset = [single]($size * 0.05)
    $side = [single]($size - 2 * $inset)
    $diameter = [single]($size * 0.4)
    $far = [single]($inset + $side - $diameter)
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddArc($inset, $inset, $diameter, $diameter, 180, 90)
    $path.AddArc($far, $inset, $diameter, $diameter, 270, 90)
    $path.AddArc($far, $far, $diameter, $diameter, 0, 90)
    $path.AddArc($inset, $far, $diameter, $diameter, 90, 90)
    $path.CloseFigure()
    $brush = New-Object System.Drawing.SolidBrush $brandColor
    $graphics.FillPath($brush, $path)
    $brush.Dispose()
    $path.Dispose()
}

function Add-Note($graphics, [int]$size) {
    $brush = New-Object System.Drawing.SolidBrush $noteColor
    $graphics.FillEllipse($brush, [single]($size * 0.29), [single]($size * 0.53), [single]($size * 0.25), [single]($size * 0.25))
    $graphics.FillRectangle($brush, [single]($size * 0.46), [single]($size * 0.22), [single]($size * 0.08), [single]($size * 0.44))
    $graphics.FillRectangle($brush, [single]($size * 0.46), [single]($size * 0.22), [single]($size * 0.24), [single]($size * 0.14))
    $brush.Dispose()
}

foreach ($density in $densities.Keys) {
    $size = $densities[$density]
    $bitmap = New-Object System.Drawing.Bitmap $size, $size
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    $graphics.SmoothingMode = 'AntiAlias'
    Add-RoundedSquare $graphics $size
    Add-Note $graphics $size
    $graphics.Dispose()
    $folder = Join-Path $resourcesRoot "mipmap-$density"
    New-Item -ItemType Directory -Force $folder | Out-Null
    $bitmap.Save((Join-Path $folder 'ic_launcher.png'), [System.Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}
