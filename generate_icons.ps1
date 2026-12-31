Add-Type -AssemblyName System.Drawing

$srcFile = "C:/Users/sahinkayadibi/AndroidStudioProjects/falcontv/falcon_icon.jfif"
$srcImg = [System.Drawing.Bitmap]::FromFile($srcFile)
$resDir = "C:/Users/sahinkayadibi/AndroidStudioProjects/falcontv/app/src/main/res"
$bgColor = $srcImg.GetPixel(0,0)
$bgBrush = New-Object System.Drawing.SolidBrush($bgColor)

function Resize-Image($destPath, $w, $h, $drawW, $drawH) {
    $bmp = New-Object System.Drawing.Bitmap($w, $h)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.FillRectangle($bgBrush, 0, 0, $w, $h)
    $x = ($w - $drawW) / 2
    $y = ($h - $drawH) / 2
    $g.DrawImage($srcImg, $x, $y, $drawW, $drawH)
    $g.Dispose()
    $bmp.Save($destPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function Resize-RoundImage($destPath, $size) {
    $bmp = New-Object System.Drawing.Bitmap($size, $size)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias

    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddEllipse(0, 0, $size, $size)
    $g.SetClip($path)

    $g.DrawImage($srcImg, 0, 0, $size, $size)
    $g.Dispose()
    $path.Dispose()
    $bmp.Save($destPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

# 1. drawable-nodpi/ic_falcon_entry_logo.png (1024x1024)
$dir = "$resDir/drawable-nodpi"
if (!(Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
Resize-Image "$dir/ic_falcon_entry_logo.png" 1024 1024 1024 1024

# 2. Cleanup old mipmap legacy icons
Get-ChildItem -Path $resDir -Filter "ic_launcher*" -Recurse | Where-Object { $_.Extension -match "\.(png|webp)$" } | Remove-Item -Force

# 3. Create new mipmap icons
$mipmaps = @{
    "mdpi" = 48;
    "hdpi" = 72;
    "xhdpi" = 96;
    "xxhdpi" = 144;
    "xxxhdpi" = 192
}

foreach ($k in $mipmaps.Keys) {
    $s = $mipmaps[$k]
    $dir = "$resDir/mipmap-$k"
    if (!(Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
    Resize-Image "$dir/ic_launcher.png" $s $s $s $s
    Resize-RoundImage "$dir/ic_launcher_round.png" $s
}

# 4. Adaptive Icon Foreground (432x432, 70% safe zone = 302x302)
$dir = "$resDir/drawable-anydpi-v26" # Wait, the requirement says mipmap-anydpi-v26, let's just put it in drawable-nodpi, or create a specific drawable.
# I'll put it in drawable-nodpi/ic_launcher_foreground.png
Resize-Image "$resDir/drawable-nodpi/ic_launcher_foreground.png" 432 432 302 302

# 5. TV Banner (640x360)
$dir = "$resDir/drawable-xhdpi"
if (!(Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
Resize-Image "$dir/ic_banner.png" 640 360 360 360

$srcImg.Dispose()
$bgBrush.Dispose()

Write-Host "Done"
