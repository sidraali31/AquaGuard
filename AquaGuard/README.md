# AquaGuard - Smart Water Distribution Monitoring (SC&D project #18)

Server (backend) + Swing dashboard (frontend), talking over sockets (see docs/PROTOCOL.md, port 5050).

## Run on Windows
1. `build.bat`          - compiles everything (needs JDK 17 or newer)
2. `run-tests.bat`      - 17 backend tests + 12 protocol tests
3. `run-server.bat`     - starts the server (keep this window open)
4. `run-dashboard.bat`  - opens the Swing dashboard

Console client (optional): `java -cp out aquaguard.client.AquaClient`
Commands: LIST | ALERTS | REPORT | HISTORY <id> | TRANSFER <from> <to> <litres> | REFILL <id> <litres> | QUIT

## Packages
- aquaguard.model    Tank (synchronized), Alert, WaterReading
- aquaguard.sensor   SimulatedSensor (one thread per tank), ReadingQueue (wait/notifyAll)
- aquaguard.monitor  Monitor + alert rules (low water, overflow, leakage)
- aquaguard.server   AquaServer (one thread per client)
- aquaguard.client   console client
- aquaguard.gui      Swing dashboard: MainWindow (Timer + SwingWorker), ServerConnection, Dialogs, ...
- aquaguard.db       JDBC (H2 or MySQL), async writer thread, optional via config.properties

## Database (optional)
Copy config.properties.example to config.properties, put the H2 jar in lib\, run the server.
