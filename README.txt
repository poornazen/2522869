Urban Wildlife Rescue Coordination System  -  RGU ID 2522869
Requires: Java 11 or newer (developed and tested on Java 21)

Compile (from this folder):
    Windows:   javac -d out src\wildliferescue\*.java test\wildliferescue\*.java
    Mac/Linux: javac -d out src/wildliferescue/*.java test/wildliferescue/*.java

Run the application (must be run from THIS folder so data/ and logs/ are found):
    java -cp out wildliferescue.Main

Run the automated tests:
    java -cp out wildliferescue.TestRunner

Folders:
    src/   application source code (package wildliferescue)
    test/  test runner (23 tests, no external libraries needed)
    data/  incidents.csv, teams.csv (sample data) and rescue_report.txt (created by menu option 8)
    logs/  app.log (created at run time)
