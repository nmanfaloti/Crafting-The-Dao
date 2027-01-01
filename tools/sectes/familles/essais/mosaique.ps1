param($dossier,$sortie,[string[]]$noms)
Add-Type -AssemblyName System.Drawing
$w=960;$h=570;$r=[math]::Ceiling($noms.Count/2);$b=New-Object Drawing.Bitmap ($w*2),($h*$r);$g=[Drawing.Graphics]::FromImage($b);$g.InterpolationMode='HighQualityBicubic'
for($i=0;$i -lt $noms.Count;$i++){$m=[Drawing.Image]::FromFile("$dossier/$($noms[$i]).png");$g.DrawImage($m,($i%2)*$w,[math]::Floor($i/2)*$h,$w,$h);$m.Dispose()}
$b.Save($sortie,[Drawing.Imaging.ImageFormat]::Png)
