# IT Cafe Forum

A small discussion forum written in Java with Servlets and JSP. Users sign in,
create topics, search them and post messages. It runs on Apache Tomcat and
keeps its data in MariaDB.

## Features

- Sign in with a username and password
- Create topics and search them by name
- Post messages in a topic
- Change your password, or reset it with a recovery code if you forget it
- Light and dark theme
- Background music player that keeps playing from page to page

## Security

- Passwords are hashed with PBKDF2-HMAC-SHA256 (600,000 iterations, random salt).
  Old SHA-256 hashes are upgraded automatically on the next sign-in.
- After 5 failed attempts, sign-in is locked for 15 minutes.
- All database queries use prepared statements.
- User text is escaped before it is shown on a page.
- Database settings come from environment variables, not from the code.

## Tech stack

Java 17+, Jakarta Servlet and JSP, Apache Tomcat 10.1, MariaDB,
Gson, HTML, CSS and JavaScript.

## Project structure

```
src/main/
├── java/            servlets (login, password, topics, messages)
│   └── utils/       helpers: database settings, password hashing, JSON
├── webapp/          pages (HTML, JSP), styles, scripts, images
│   └── WEB-INF/lib/ MariaDB driver and Gson
├── schema.sql       creates the database and a test user
└── deploy.sh        compiles the code and copies it into Tomcat
```

## Running it locally

You need JDK 17 or newer, MariaDB and
[Apache Tomcat 10.1](https://tomcat.apache.org/download-10.cgi).

1. Create the database:

   ```bash
   mariadb -u root -p < src/main/schema.sql
   ```

2. Create a database user for the app (choose your own password):

   ```sql
   CREATE USER 'forum'@'localhost' IDENTIFIED BY 'your-password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON projectdb.* TO 'forum'@'localhost';
   ```

3. Copy the settings file and fill in your values:

   ```bash
   cp .env.example .env
   ```

   | Variable      | Meaning                    | Default                                   |
   |---------------|----------------------------|-------------------------------------------|
   | `DB_URL`      | JDBC address of the database | `jdbc:mariadb://127.0.0.1:3306/projectdb` |
   | `DB_USER`     | database user              | `root`                                    |
   | `DB_PASSWORD` | password of that user      | empty                                     |

4. Build and deploy (Tomcat unpacked in `~/tomcat`, or set `TOMCAT=...`):

   ```bash
   ./src/main/deploy.sh
   ```

5. Start Tomcat with the settings from `.env`:

   ```bash
   set -a; . ./.env; set +a
   ~/tomcat/bin/startup.sh
   ```

6. Open http://localhost:8080/forum/ and sign in with the test user
   `test` / `test123`.

The music tracks are not included. See
[src/main/webapp/audio/README.md](src/main/webapp/audio/README.md).

## License

[MIT](LICENSE)
