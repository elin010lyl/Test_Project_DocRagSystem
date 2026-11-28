@echo off
rem Start backend (Spring Boot 3, port 8080)
rem Uses workspace portable JDK 17, no system JAVA_HOME change needed
set "JAVA_HOME=c:\Users\Administrator\Downloads\doc-rag-system-workspace\tools\jdk\jdk-17.0.20.1+1"
cd /d "%~dp0backend"
echo [doc-rag] Using JDK: %JAVA_HOME%
echo [doc-rag] Starting backend: http://localhost:8080  (Ctrl+C to stop)
echo [doc-rag] Keep this window OPEN while using the system.
call mvnw.cmd spring-boot:run
pause
