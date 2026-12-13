# Plagiarism Detection Using Word Frequency

Reads text, PDF (.pdf) and Word (.docx) files, cleans them, compares word frequencies and phrases, and writes a report.
Java 8 or newer. No libraries needed (the database part needs one optional jar).

## How to run
Linux / Mac: `./run.sh`  Windows: `run.bat`

```
./run.sh                      menu
./run.sh a.txt b.txt          compare your own files and exit
./run.sh --demos              run all concept demos
./run.sh --test               run the 53 tests
```
Or by hand:
```
javac -d out $(find src -name "*.java")
java -cp out plagiarism.app.Main
```
Using an IDE (Eclipse / IntelliJ / VS Code): open the folder, mark `src` as the source folder, run `plagiarism.app.Main`
from the project folder (it needs the `docs/` folder in the working directory).

**Database (optional):** put an SQLite JDBC jar in `lib/` (see `lib/README.txt`). Without it the program prints
"Database skipped" and everything else still works.

## Folders
| Folder | Content |
|---|---|
| `src/main/java/plagiarism/...` | source code in packages: model, similarity, text, files, threads, db, service, util, demo, app, test |
| `docs/` | input text files that menu item 1 compares |
| `samples/` | a bad text file and a bad CSV file for testing validation |
| `output/` | `report.txt`, `results.csv` (and the database) are written here |
| `documentation/` | project documentation, sample run, test output, demo output |

## How it works (6 steps)
1. **Read** files with 2 threads (`DocumentProducer` / `DocumentConsumer` / `SharedBuffer`)
2. **Clean** text: lowercase, remove punctuation (`TextCleaner`)
3. **Count** each word, one thread per document (`WordFrequency`, `FrequencyTask`)
4. **Find common phrases** of 3 words (`PhraseFinder`)
5. **Similarity %**: cosine (counts), jaccard (vocabulary), phrase overlap; final = average of cosine and phrase overlap
6. **Report**: `output/report.txt` and `output/results.csv`; optional database

Verdict: 70%+ HIGH, 40-70% MODERATE, below 40% LOW.

## Read next
`documentation/PROJECT_DOCUMENTATION.md`: problem definition, use cases, class structure, data model, data flow,
database design, test evidence, code walkthrough and a table showing where every syllabus topic is used.
