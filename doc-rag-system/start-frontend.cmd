@echo off
rem Start frontend (Vite dev, port 5173, /api proxied to 8080)
cd /d "%~dp0frontend"
echo [doc-rag] Starting frontend: http://localhost:5173  (Ctrl+C to stop)
echo [doc-rag] Keep this window OPEN, then open http://localhost:5173 in your browser.
call npm.cmd run dev
pause
