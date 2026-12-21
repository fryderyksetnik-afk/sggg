SGGG - Sprawdź Gdzie Gra Gracz (Fabric 1.21.4)

JAK ZBUDOWAĆ
1. Zainstaluj JDK 21 oraz Gradle (albo otwórz folder w IntelliJ IDEA - sam pobierze Gradle).
2. W folderze projektu: gradle build
3. Gotowy mod: build/libs/sggg-1.0.0.jar
4. Wrzuć jar do .minecraft/mods razem z Fabric Loader 1.21.4 i Fabric API.

JAK UŻYWAĆ
Menu główne -> przycisk SGGG po lewej -> wpisz nick -> Szukaj (lub Enter).
Mod odpytuje serwery z Twojej listy w grze oraz z pliku config/sggg_servers.txt
(tworzy się sam przy pierwszym użyciu, wpisz tam dodatkowe adresy, po jednym w linii).

OGRANICZENIA
Mod używa zwykłego pingu serwera, który zwraca tylko PRÓBKĘ graczy (zwykle max 12).
Duże serwery często ukrywają listę. Dlatego mod znajdzie gracza tylko wtedy, gdy
serwer pokaże go w próbce.

BUDOWA BEZ INSTALOWANIA NICZEGO (GitHub)
1. Załóż darmowe konto na github.com i utwórz nowe repozytorium (New repository).
2. Wgraj do niego zawartość folderu sggg (przycisk "uploading an existing file"),
   razem z ukrytym folderem .github.
3. Wejdź w zakładkę Actions -> poczekaj ok. 2-3 minuty na zielony znaczek.
4. Kliknij ukończone uruchomienie -> na dole w sekcji Artifacts pobierz "sggg-mod".
   W środku jest sggg-1.0.0.jar.
