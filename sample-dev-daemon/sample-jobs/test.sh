#!/bin/bash

echo "Starting work for 10 seconds..."
for (( i=1; i<=10; i++ )); do
    echo "$i seconds have passed"
    sleep 1
done
echo "Work completed successfully!"
