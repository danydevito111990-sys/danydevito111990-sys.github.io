# BACKUP PRO 0.5.0 TEST

Natywny Android, Java, Gradle 8.9, JDK 17, SDK 35. Aplikacja nie deklaruje INTERNET. Kod testowy, bez potwierdzonej kompilacji i testów na urządzeniu.

## Funkcje
- Eksport pakietów APK, kontaktów, dostępnych SMS i połączeń, mediów, ręcznie wybranych dokumentów.
- Archiwum BPRO1: 5 bajtów ASCII, 16 bajtów soli, 12 bajtów nonce, AES-256-GCM z 16-bajtowym tagiem; nagłówek jako AAD, PBKDF2-HMAC-SHA256 600000 iteracji, plaintext ZIP.
- Weryfikacja i eksport ZIP na Androidzie do 24 MB zaszyfrowanego archiwum. Większe kopie odszyfruj na komputerze.
- Instalacja odzyskanych APK: wybierz wszystkie pliki z jednego katalogu pakietu po rozpakowaniu zweryfikowanego ZIP; Android wymaga potwierdzenia. Kompatybilność splitów zależy od urządzenia.
- Odzyskanie kontaktów jako zbiorczy VCF ze zweryfikowanego archiwum; import przez systemową aplikację Kontakty, zależny od urządzenia i zatwierdzenia użytkownika. Nie usuwa istniejących kontaktów; mogą powstać duplikaty.
- Osobny wybór własnych eksportów danych aplikacji i menedżerów haseł jako plików do zaszyfrowanej kopii. Nie ma automatycznego odczytu magazynów haseł ani importu ich zawartości.
- Brak automatycznego importu prywatnych danych aplikacji, haseł, SMS, MMS i historii połączeń. Nie używaj jako jedynej kopii.

## Kompilacja
GitHub Actions > BACKUP PRO Android > Run workflow > main. Domyślna kompilacja tworzy debug APK w Artifacts, weryfikuje podpis APK i dołącza SHA-256. Nie zakładaj, że klucz debug jest stały na różnych runnerach.

## Stałe podpisywanie wydania
Wygeneruj prywatny klucz Android Studio (Generate Signed Bundle / APK) lub użyj istniejącego klucza przeznaczonego dla pl.backuppro. Zachowaj zaszyfrowaną kopię klucza i hasła offline. Nie wysyłaj ich do czatu ani repozytorium.
W Settings > Secrets and variables > Actions skonfiguruj BPRO_KEYSTORE_BASE64 (zawartość keystore w Base64), BPRO_STORE_PASSWORD, BPRO_KEY_ALIAS, BPRO_KEY_PASSWORD. Base64 nie jest szyfrowaniem: traktuj jako sekret. Repozytorium jest publiczne, nigdy nie zapisuj klucza w commitach.
Uruchom workflow z signed_release=true. Artefakt BACKUP-PRO-signed-APK zawiera podpisany APK i SHA-256. Instalacja aktualizacji wymaga tej samej tożsamości pakietu i klucza oraz odpowiedniego versionCode. Nie usuwaj istniejącej aplikacji w celu obejścia konfliktu podpisów bez zabezpieczenia danych.
