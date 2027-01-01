# Une fois par machine : fabrique le petit mod appareil photo et les listes de bibliothèques. Usage : bash preparer.sh <dossier de travail>
set -e; ICI="$(cd "$(dirname "$0")" && pwd -W)"; R="$(cd "$ICI/../../../.." && pwd -W)"; T="$1"; mkdir -p "$T/cam/out/META-INF"; J="$(ls -d ~/.gradle/jdks/eclipse*.2/bin | head -1)"
cd "$R"; ./gradlew.bat -q -I "$ICI/cp.init.gradle" :dumpRun "-DdumpTo=$T/cp.txt"; cp "$T/cp.txt" "$T/cpc.txt"
"$J/javac" "@$T/cp.txt" -d "$T/cam/out" "$ICI/cam/Cam.java"; cp "$ICI/cam/neoforge.mods.toml" "$T/cam/out/META-INF/"; echo prêt
