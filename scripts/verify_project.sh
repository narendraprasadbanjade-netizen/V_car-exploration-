#!/usr/bin/env bash
set -euo pipefail

echo "=== Wild World — Phase 1 Verification ==="
for path in \
  "metadata.json" \
  "firebase-blueprint.json" \
  "firestore.rules" \
  "firebase.json" \
  "firestore.test.js" \
  "app/src/main/java/com/example/engine/core/GameModels.kt" \
  "app/src/main/java/com/example/engine/world/ProceduralWorldGenerator.kt" \
  "app/src/main/java/com/example/engine/physics/SimulationEngine.kt" \
  "app/src/main/java/com/example/engine/audio/ProceduralAudioEngine.kt" \
  "app/src/main/java/com/example/engine/data/WildWorldDatabase.kt" \
  "app/src/main/java/com/example/engine/ai/GeminiStudioAssistant.kt" \
  "app/src/main/java/com/example/engine/builder/ProjectBuilderAgent.kt"
do
  if [ ! -f "$path" ]; then
    echo "MISSING: $path"
    exit 1
  fi
  echo "OK: $path"
done

echo "Checking prohibited auth patterns..."
if grep -rnE "signInAnonymously|signInWithEmailAndPassword" app/src/main/; then
  echo "ERROR: Prohibited auth fallback found!"
  exit 1
fi
echo "ALL CHECKS PASSED"
