# DevTools Quick Start

## Start Backend with Auto-Restart

### Command Line:
```bash
cd C:\Users\HP\Documents\DISCADOR-1\backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### IntelliJ IDEA:
1. Edit Run Configuration
2. Add to "Active profiles": `dev`
3. Click Run

### Eclipse/STS:
1. Right-click project -> Run As -> Run Configurations
2. Add to "Program arguments": `--spring.profiles.active=dev`
3. Click Run

## Verify It's Working

Look for these messages in console:
```
The following 1 profile is active: "dev"
LiveReload server is running on port 35729
```

## Test Auto-Restart

1. Start backend with dev profile
2. Edit any Java file (add a comment)
3. Save the file (Ctrl+S)
4. Watch console for: "Restarting due to 1 class path change"
5. Application restarts automatically in 2-4 seconds!

## IntelliJ Auto-Compile Setup

For automatic restart on save:

1. File -> Settings -> Build, Execution, Deployment -> Compiler
   - Check: "Build project automatically"

2. Press Ctrl+Shift+A -> Search "Registry"
   - Enable: `compiler.automake.allow.when.app.running`

## What You Get

- Automatic restart on code changes
- No manual stop/start needed
- 2-4 second restart time
- SQL query logging (dev mode)
- Enhanced debugging logs

## Important Notes

- Use `dev` profile ONLY for local development
- Production automatically has DevTools disabled
- WebSocket connections will reconnect after restart
- Static files (HTML, CSS, JS) don't trigger restart

## Full Documentation

See: C:\Users\HP\Documents\DISCADOR-1\DEVTOOLS_SETUP_GUIDE.md
