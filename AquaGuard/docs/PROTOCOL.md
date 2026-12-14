# AquaGuard Socket Protocol (backend ke liye)

## Connection
- Host `localhost`, port **5050**, encoding UTF-8.
- Client ek line mein ek command bhejta hai. GUI har command par naya connection kholta aur band karta hai; server ko ye sambhalna hai.
- Har reply ki pehli line `OK` ya `ERROR|CODE|message`, aakhri line `END`.
- Fields `|` se alag hain, is liye naam/message mein `|` na ho.
- Numbers mein dot decimal, comma nahi (Java mein `Locale.US`).
- Time format: `2026-12-12T14:30:05`.
- Tank ID text hai, bina space ke (jaise `T1`).

## Commands
| Command | OK aur END ke darmiyan lines |
|---|---|
| `LIST` | `TANK\|id\|building\|capacityLitres\|levelLitres` |
| `ALERTS` | `ALERT\|number\|time\|tankId\|type\|message` (naya pehle, max 100) |
| `HISTORY <id>` | `READING\|time\|levelLitres\|changeLitres` (purana pehle, aakhri 50) |
| `REFILL <id> <litres>` | `MSG\|message` |
| `TRANSFER <from> <to> <litres>` | `MSG\|message` |
| `REPORT` | `REPORT\|tankId\|readingCount\|averageLevelLitres\|alertCount` |

Alert types: `LOW` (20% se kam), `OVERFLOW` (95% ya zyada), `LEAK`, `CONSUMPTION`.

Error codes: `UNKNOWN_COMMAND`, `UNKNOWN_TANK`, `BAD_AMOUNT`, `NOT_ENOUGH_WATER`, `OVER_CAPACITY`, `SERVER_ERROR`.
Jo command abhi bani nahi, us par `UNKNOWN_COMMAND` bhejein.

## Misaal
    > LIST
    OK
    TANK|T1|Block A|5000.0|3200.0
    END
    > REFILL T9 100
    ERROR|UNKNOWN_TANK|Tank T9 nahi mila
    END
