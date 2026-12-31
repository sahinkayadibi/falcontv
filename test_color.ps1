Add-Type -AssemblyName System.Drawing
$img = [System.Drawing.Bitmap]::FromFile('falcon_icon.jfif')
$bgColor = $img.GetPixel(0, 0)
$hexColor = "#"
Write-Output "Image size: $($img.Width) x $($img.Height)"
Write-Output "Background Color: $hexColor"
$img.Dispose()
