Urban Wildlife Rescue Coordination System
A Java console application that records wildlife rescue incidents, ranks them by priority and assigns suitable rescue teams.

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

Project structure:
    src/   application source code (package wildliferescue)
    test/  automated test runner
    data/  CSV data files and the generated report
    logs/  application log

Menu options:
    1 Report incident, 2 List incidents, 3 View incident, 4 Register team,
    5 List teams, 6 Search and assign team, 7 Update status,
    8 Generate report, 9 Concurrency demo, 0 Exit

Features:
- Report incidents with automatic priority (Critical, High, Medium, Low)
- Register rescue teams and match them to incidents
- Assign teams, update incident status and generate reports
- CSV file storage, custom exceptions and multithreading

Priority levels: 70+ Critical, 50-69 High, 30-49 Medium, below 30 Low.
Score uses animal condition, immediate danger, number of animals and location risk.

CSV files: lists inside a column are separated by "|".
Example: skills = bird handling|climbing

Troubleshooting:
- If data does not load, run the program from the project folder.
- If "javac" is not recognised, install a JDK (version 11 or newer).

Tests: run wildliferescue.TestRunner. All 23 tests should print PASS.

Known limitations: console interface only; CSV storage suits one running instance.

Sample data:
data/teams.csv has 5 teams and data/incidents.csv has 2 incidents, so the menu options can be tried straight away.

Author: Poorna Methsith Chaminda Senarathna (RGU ID 2522869)
Module: CM2601 Object Oriented Development