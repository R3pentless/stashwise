# Strona na Modrinth (polski)

Modrinth ma jedną stronę opisu na projekt. Ten tekst można wkleić pod angielskim (sekcja "Po polsku")
albo trzymać w repo dla polskich odbiorców.

**Krótki opis (≤120 znaków):** Szukaj, sortuj i chowaj: znajdź przedmiot w pobliskich skrzyniach, wrzuć wszystko jednym klawiszem, craftuj z magazynu.

---

## Opis

**Stashwise robi porządek ze skrzyniami za ciebie.** Wpisz i znajdź, jeden klawisz sortuje, drugi chowa wszystko
na miejsce. Bez nowych bloków i bez konfiguracji.

### W każdej skrzyni, beczce i shulkerze (działa na każdym serwerze)
- **Pole wyszukiwania**: pasujące przedmioty świecą, reszta jest przygaszona. Szuka po nazwie, id oraz
  w zawartości shulkerów i worków. Działa bez polskich znaków (`zelazo` znajdzie `żelazo`).
- **Sortowanie** (klawisz **R** albo przycisk): wg kategorii, nazwy, liczby albo id. Najpierw łączy niepełne stosy.
- **Wrzuć pasujące**: przenosi tylko to, co już leży w pojemniku. Pasek szybkiego wyboru zostaje.
- **Weź pasujące**: zabiera z pojemnika wszystkie stosy przedmiotów, które już nosisz.
- **Zablokowane sloty**: przytrzymaj **lewy Alt** i kliknij slot. Akcje wrzucania nigdy go nie ruszą.

### Wokół ciebie (gra jednoosobowa i host LAN)
- **Szukanie globalne** (**Y**): przeszukuje wszystkie skrzynie w promieniu 24 bloków, od najbliższej. Po kliknięciu
  wyniku skrzynia dostaje **obrys widoczny przez ściany**.
- **Wrzuć do pobliskich skrzyń** (**Z**): każdy przedmiot z ekwipunku trafia do pobliskiej skrzyni, w której
  już leży taki sam.
- **Crafting ze skrzyń**: przełącznik na stole rzemieślniczym. Księga receptur dobiera brakujące składniki
  ze skrzyń w promieniu 8 bloków.

### Uczciwie
- Tylko skrzynie, które możesz otworzyć ręką: szanuje działki i moduły ochrony, zamki z gry i ochronę spawnu.
- Nie rusza nieotwartych skrzyń z łupem, więc łup losuje się dopiero przy twoim otwarciu.
- Skanuje tylko załadowane chunki, z limitem pojemników i krótką pamięcią podręczną, więc nie laguje.

### Ustawienia
Wszystko jest w `config/stashwise.toml` albo w oknie ustawień (Mod Menu, lista modów NeoForge albo `/stashwise config`).
Można zmienić: promienie, limit skanowania, wyłączniki funkcji, kolor i czas obrysu, wykluczone bloki i tryb sortowania.
`/stashwise reload` wczytuje zmiany bez restartu. Każdy klawisz da się zmienić.

### Gra wieloosobowa?
Funkcje w oknie pojemnika działają na **każdym serwerze**, także bez moda: to zwykłe kliknięcia.
Funkcje globalne (szukanie globalne, wrzucanie do pobliskich, crafting ze skrzyń) potrzebują pomocy serwera.
W tej wersji działają w grze jednoosobowej i u hosta LAN. **Obsługa serwerów będzie w aktualizacji.**

Tłumaczenia: angielski i polski.
