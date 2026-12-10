Campus Equipment Desk

A Java desktop app for lending campus equipment and tracking returns and repairs.

Get the project

Accept the GitHub invitation. On the repository page, use Code > Download ZIP and
extract it. If you use Git, you can clone it instead:

    git clone https://github.com/blazeagain47/cs166-equipment-desk.git
    cd cs166-equipment-desk

Open a terminal in the extracted or cloned folder. Install a JDK (17 or newer)
and PostgreSQL with its command-line tools available in the terminal. Start the
PostgreSQL server before loading the sample data.

Set up the database

Run these commands once on a new database. Replace postgres with your local
PostgreSQL user if needed.

    createdb -U postgres equipment_desk
    psql -U postgres -d equipment_desk -v ON_ERROR_STOP=1 -f sql/01_schema.sql
    psql -U postgres -d equipment_desk -v ON_ERROR_STOP=1 -f sql/02_sample_data.sql

Compile and run

In PowerShell on Windows:

    New-Item -ItemType Directory -Force lib | Out-Null
    Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.8/postgresql-42.7.8.jar' -OutFile 'lib/postgresql-42.7.8.jar'
    $env:DESK_DB_URL = "jdbc:postgresql://localhost:5432/equipment_desk"
    $env:DESK_DB_USER = "postgres"
    $env:DESK_DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "PostgreSQL password" -AsSecureString)).Password
    javac --release 17 -d build src/EquipmentDesk.java src/DeskDatabase.java src/Reports.java
    java -cp "build;lib/postgresql-42.7.8.jar" EquipmentDesk

In Bash on macOS or Linux:

    mkdir -p lib
    curl -fL 'https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.8/postgresql-42.7.8.jar' -o lib/postgresql-42.7.8.jar
    export DESK_DB_URL="jdbc:postgresql://localhost:5432/equipment_desk"
    export DESK_DB_USER="postgres"
    read -rsp "PostgreSQL password: " DESK_DB_PASSWORD
    printf '\n'
    export DESK_DB_PASSWORD
    javac --release 17 -d build src/EquipmentDesk.java src/DeskDatabase.java src/Reports.java
    java -cp "build:lib/postgresql-42.7.8.jar" EquipmentDesk

Use your own database password. Adjust the port, database name, and username in
the connection settings if they differ from the examples above.

Try it

For the date reports, use 2026-11-15 to reproduce the sample results. In the
Equipment tab, search by tag, description, or category. For checkout, use the
equipment IDs from that tab. Separate multiple IDs with commas. In Loans each
row represents one item. Equipment with loan or repair history stays in the
database. To take an item out of service, edit its status once it is returned.

Run the index comparison

Use a separate database because the test adds many records. Run it once on a
fresh copy of the sample data.

    createdb -U postgres desk_performance
    psql -U postgres -d desk_performance -v ON_ERROR_STOP=1 -f sql/01_schema.sql
    psql -U postgres -d desk_performance -v ON_ERROR_STOP=1 -f sql/02_sample_data.sql
    psql -U postgres -d desk_performance -v ON_ERROR_STOP=1 -f sql/03_index_test.sql

The recorded plans and execution times are in docs/Index_Results.txt.

