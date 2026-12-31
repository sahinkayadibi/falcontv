Add-Type -AssemblyName System.Drawing
$img = [System.Drawing.Bitmap]::FromFile("C:/Users/sahinkayadibi/AndroidStudioProjects/falcontv/falcon_icon.jfif")
$c = $img.GetPixel(0,0)
$hex = "#{0:X2}{1:X2}{2:X2}" -f $c.R, $c.G, $c.B
Write-Host "Size: $($img.Width)x$($img.Height) Color: $hex"
$img.Dispose()
