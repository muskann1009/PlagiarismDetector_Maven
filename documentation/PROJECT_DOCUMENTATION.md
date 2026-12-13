# Plagiarism Detection Using Word Frequency: Project Documentation

## 1. Problem definition
Teachers need a quick way to find out whether two submissions are suspiciously similar. This program reads
text documents, counts how often each word is used, finds phrases the documents share, and reports a
similarity percentage with a verdict (HIGH / MODERATE / LOW) for every pair of documents.

## 2. Use cases
| # | Use case | Menu item |
|---|---|---|
| 1 | Compare every .txt file in the `docs/` folder | 1 |
| 2 | Compare files chosen by the user (bad files are skipped, not fatal) | 2 |
| 3 | Compare two texts typed on the keyboard | 3 |
| 4 | Sort, search, filter, page through and summarise the results | 4 |
| 5 | Save / read / update / delete results in a database (JDBC) | 5 |
| 6 | Import `results.csv` again and validate every line | 6 |
| 7 | Learn: run short demos of each Java topic | 7 |

## 3. Package / class structure
```
plagiarism
 |- model       Document, WordFrequency, ComparisonResult, ResultRecord, Pair<A,B>,
 |              InvalidDocumentException (checked), CsvFormatException (unchecked)
 |- similarity  Similarity (interface) <- BaseSimilarity (abstract) <- CosineSimilarity, JaccardSimilarity
 |- text        TextCleaner, PhraseFinder
 |- files       FileHandler (character streams, byte streams, StreamTokenizer, CSV)
 |- threads     SharedBuffer<T>, DocumentProducer, DocumentConsumer, FrequencyTask
 |- db          DatabaseHelper (JDBC)
 |- service     PlagiarismChecker, ResultManager, ReportGenerator
 |- util        Helper (generic methods)
 |- demo        ObjectDemo, StringDemo, ExceptionDemo, CollectionDemo, StreamDemo, ThreadDemo
 |- app         Main (console menu)
 |- test        TestRunner
```
Rule of thumb: `model` holds data, `service` holds logic, `files`/`db` talk to storage, `app` talks to the user.

## 4. Data model
| Class | Fields | Meaning |
|---|---|---|
| Document | name, text | one input file (validated: not empty, has letters or digits) |
| WordFrequency | words[], Map word -> count | result of analysing one document |
| ComparisonResult | docA, docB, cosine, jaccard, phraseOverlap, commonPhrases | result for one pair; `finalScore = (cosine + phraseOverlap) / 2` |
| ResultRecord | id, docA, docB, score, verdict | one database row as an object |

Verdict: score >= 70 HIGH, >= 40 MODERATE, otherwise LOW.

### Collection and persistence choices
| Need | Choice | Why |
|---|---|---|
| Results list we sort and read | `ArrayList` | fast index access, `Collections.sort` |
| Word -> count | `HashMap` (`TreeMap` for A-Z view) | fast lookup |
| Unique phrases in original order | `LinkedHashSet` | no duplicates + keeps order |
| Stop words | `HashSet` | fast `contains` |
| Sorted unique document names | `TreeSet` | sorted automatically |
| Producer/consumer box | `Queue` (`LinkedList`) | first in, first out |
| Top N results | `PriorityQueue` | biggest score comes out first |
| Action history | `ArrayDeque` as stack | newest first |
| Results from threads | `ConcurrentHashMap` | safe for several writers |
| Saved results | CSV file (always) + SQLite via JDBC (optional) | CSV works anywhere; DB allows queries |

## 5. Data flow
```
 docs/*.txt  --(FileHandler)-->  DocumentProducer thread --SharedBuffer--> DocumentConsumer thread
                                                                                  |
                                                                          List<Document>
                                                                                  |
                         one FrequencyTask thread per document (TextCleaner -> WordFrequency)
                                                                                  |
                       every pair: Cosine + Jaccard + PhraseFinder  -> ComparisonResult
                                                                                  |
                                                        ResultManager (sort / filter / top N)
                                      |                          |                         |
                              ReportGenerator            FileHandler (CSV)          DatabaseHelper (JDBC)
                          output/report.txt            output/results.csv           output/plagiarism.db
```

The 6 processing steps: **read -> clean -> count -> find phrases -> score -> report.**

## 6. Database design
One table, created by `DatabaseHelper.createTable()`:

| Column | Type | Notes |
|---|---|---|
| id | INTEGER PRIMARY KEY | generated automatically |
| doc_a, doc_b | TEXT NOT NULL | names of the two documents |
| cosine, jaccard, phrase_overlap | REAL | the three scores |
| final_score | REAL | average of cosine and phrase overlap |
| verdict | TEXT | HIGH / MODERATE / LOW text |

SQL used: `CREATE TABLE`, `INSERT`, `SELECT ... WHERE final_score >= ? ORDER BY`, `SELECT COUNT(*)`,
`UPDATE ... WHERE id = ?`, `DELETE ... WHERE id = ?`.

JDBC architecture: `Main -> DatabaseHelper -> java.sql (JDBC API) -> sqlite-jdbc driver -> output/plagiarism.db`.
URL: `jdbc:sqlite:output/plagiarism.db`. `DriverManager.getConnection(url)` returns the `Connection`.

| CRUD | Method | Statement type |
|---|---|---|
| Create | `saveAll` (one transaction, commit / rollback) | PreparedStatement |
| Read | `readAll`, `readAtLeast`, `count` | PreparedStatement / Statement + ResultSet |
| Update | `updateVerdict` | PreparedStatement |
| Delete | `delete`, `clearAll` | PreparedStatement / Statement |

Every value goes in through a `?` parameter, so SQL injection is impossible. Connections, statements and result sets
are opened in try-with-resources and closed automatically.

## 7. Where concurrency is used (and why)
* **Producer-consumer** (`SharedBuffer`, `DocumentProducer`, `DocumentConsumer`): one thread reads files from disk while
  another collects them. `put()` waits when the box is full, `take()` waits when it is empty (`wait` / `notifyAll`
  inside `synchronized` methods, always in a `while` loop). The producer calls `setFinished()` in a `finally` block.
* **One thread per document** (`FrequencyTask`): cleaning and counting different documents are independent jobs, so
  they run at the same time. The results go in a `ConcurrentHashMap`; the main thread `join()`s all workers first.
* Comparing pairs is NOT threaded: it is tiny work, and threads would only add complexity.
* `ThreadDemo` (menu 7 -> 6) shows lifecycle states, daemon threads, priorities, interrupt, race conditions,
  synchronized method/block, `AtomicInteger` and `volatile`.

## 8. Testing and refinement
`TestRunner` has 53 tests (see `test-output.txt`). Every test follows the structure used on coding platforms:
input -> run -> compare expected with actual -> PASS/FAIL. It also checks exceptions (`expectException`).
Run: `./run.sh --test`.

### Problems found while reviewing the original code, and the fixes
| Problem found | Fix |
|---|---|
| A text such as `!!! ???` passed validation and produced one empty "word" | `Document` now needs a letter or digit; `TextCleaner.toWords` returns an empty array for empty text |
| If the producer thread crashed, the consumer waited forever | `setFinished()` moved into a `finally` block |
| CSV import accepted any text (`abc` as a score) and crashed with a raw exception | `parseRow` validates columns / numbers / 0-100 range, throws `CsvFormatException` with the line number |
| Two files with the same name overwrote each other in the maps | `PlagiarismChecker` rejects duplicate names with a clear message |
| Floating point could give 100.00000000000001 | `ComparisonResult` validates and caps at 100 |
| Files were read with the platform's default character set | UTF-8 is used explicitly |
| Database update assumed a row with id 1 existed | update/delete now work on an id the user chooses and report how many rows changed |
| `Main` did everything in one long method | split into `PlagiarismChecker`, `ResultManager`, `ReportGenerator`, `FileHandler` (duplication removed) |
| Byte-by-byte file copy | copies with a 4 KB buffer |

Debugging tips used: read the exception message and its line number, print intermediate values, run one test at a time
by calling a single `xxxTests()` method, and check boundary values (empty file, one document, score exactly 70 / 40).

## 9. Code walkthrough (reading order)
1. `model/Document` -> a validated input file. `model/ComparisonResult` -> a result that can compare itself.
2. `text/TextCleaner`, `model/WordFrequency` -> text becomes counted words.
3. `similarity/*` -> interface `Similarity`, abstract `BaseSimilarity`, two formulas (polymorphism).
4. `text/PhraseFinder` -> common 3-word phrases.
5. `threads/*` -> how files are read and analysed with threads.
6. `service/PlagiarismChecker` -> connects steps 1-5 and fills the 2D similarity matrix.
7. `service/ResultManager`, `service/ReportGenerator` -> sort / filter / print.
8. `files/FileHandler`, `db/DatabaseHelper` -> save and load.
9. `app/Main` -> the menu that calls everything.

## 10. Topic map (syllabus -> code)
| Topic | Where |
|---|---|
| Classes, objects, methods, constructors, `this`, `static` | `Document` (overloaded constructors, `this(...)`, static counter), `ComparisonResult` (static constants, overloaded `getLevel`) |
| Inheritance, polymorphism, abstraction, interfaces | `Similarity`, `BaseSimilarity`, `Cosine/JaccardSimilarity`, `ObjectDemo` (Person / Student / Teacher / Submission) |
| Multi-dimensional arrays | similarity matrix in `PlagiarismChecker` and `ReportGenerator`; marks table in `ObjectDemo` |
| String immutability, pool, StringBuilder / StringBuffer, wrappers | `StringDemo`, `TextCleaner`, `ReportGenerator`, `Integer` in `WordFrequency`, `Double.parseDouble` in `FileHandler` |
| Checked / unchecked exceptions, try / catch / finally, multi-catch, propagation, throw / throws, custom exceptions | `ExceptionDemo`, `InvalidDocumentException`, `CsvFormatException`, `DocumentProducer`, `Main` |
| Input validation, console programs, test structure | `Main.readInt` / `readDouble`, `TestRunner` |
| ArrayList, LinkedList, HashSet, LinkedHashSet, TreeSet | `ResultManager`, `PhraseFinder`, `CollectionDemo` |
| HashMap, LinkedHashMap, TreeMap, Queue / Deque / PriorityQueue | `WordFrequency`, `SharedBuffer`, `ResultManager`, `CollectionDemo` |
| Iterator / ListIterator, Comparable / Comparator, Collections utilities | `ResultManager.removeBelow / forwardAndBackward / sortByName`, `ComparisonResult`, `CollectionDemo` |
| Multiprogramming vs multithreading, process vs thread, concurrency vs parallelism | `ThreadDemo` parts 1-2 |
| Thread / Runnable, start / run, sleep, join, interrupt | `ThreadDemo`, `PlagiarismChecker` |
| Thread states, daemon, priority | `ThreadDemo` parts 3 and 5, `PlagiarismChecker.readDocuments` prints states |
| Race conditions, synchronized, atomicity, visibility | `ThreadDemo` parts 6-7 |
| wait / notify / notifyAll, producer-consumer | `SharedBuffer`, `DocumentProducer`, `DocumentConsumer`, `ThreadDemo` part 8 |
| JDBC, DriverManager, Connection, Statement, PreparedStatement, CRUD, ResultSet | `DatabaseHelper` |
| Lambdas, functional interfaces, method references | `StreamDemo`, `ResultManager`, `Main.findFiles` |
| Streams: filter, map, sorted, distinct, limit, skip, laziness | `WordFrequency`, `ResultManager.atLeast / page`, `StreamDemo` |
| Generics: classes, methods, diamond, bounded / wildcard | `Pair<A,B>`, `SharedBuffer<T>`, `Helper` |
| Byte / character streams, StreamTokenizer, FileInputStream / OutputStream / Reader / Writer | `FileHandler` |
| CSV read / write, validation, collection import / export | `FileHandler.exportCsv / importCsv` |

## 11. Known limits
* Similarity is based on word counts and 3-word phrases. It cannot detect copied ideas written in different words.
* File paths typed in menu item 2 cannot contain spaces.
* The database part needs the SQLite JDBC jar (`lib/`). Without it the program runs and says "Database skipped".
