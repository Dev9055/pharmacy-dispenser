#!/bin/zsh
set -e
cd "$(dirname "$0")"

export PATH="/opt/homebrew/opt/openjdk/bin:$PATH"
mkdir -p lib

# Free port 8080
OLD_PIDS=$(lsof -ti:8080 2>/dev/null || true)
if [ -n "$OLD_PIDS" ]; then
  echo "Stopping previous server on port 8080 (PID: $OLD_PIDS)..."
  kill -9 $OLD_PIDS 2>/dev/null || true
  sleep 1
fi

echo "Compiling Pharmacy Dispenser & JLearn ML Library..."
javac -cp ".:lib/*" hospital/pharmacy/*.java javaml/*/*.java

echo "Starting DispenserApp..."
java -cp ".:lib/*" hospital.pharmacy.DispenserApp "$@"
