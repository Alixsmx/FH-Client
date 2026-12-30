Add-Type -AssemblyName System.Windows.Forms,System.Drawing;
$c = [System.Windows.Forms.Clipboard]; $f = $env:FH_PLIK;
if ($c::ContainsFileDropList()) { Copy-Item -LiteralPath $c::GetFileDropList()[0] -Destination $f -Force }
elseif ($c::ContainsData('PNG')) { $s = $c::GetData('PNG'); [IO.File]::WriteAllBytes($f, $s.ToArray()) }
elseif ($c::ContainsImage()) { $c::GetImage().Save($f, [System.Drawing.Imaging.ImageFormat]::Png) }
