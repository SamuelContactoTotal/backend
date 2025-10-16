#!/bin/bash

# Script para corregir los errores de tipos enum en el backend

cd "$(dirname "$0")"

# Corregir CallStatus enum
find src/main/java -type f -name "*.java" -exec sed -i \
  -e 's/\.setStatus("INITIATED")/\.setStatus(Call\.CallStatus\.INITIATED)/g' \
  -e 's/\.setStatus("DIALING")/\.setStatus(Call\.CallStatus\.DIALING)/g' \
  -e 's/\.setStatus("RINGING")/\.setStatus(Call\.CallStatus\.RINGING)/g' \
  -e 's/\.setStatus("ANSWERED")/\.setStatus(Call\.CallStatus\.ANSWERED)/g' \
  -e 's/\.setStatus("CONNECTED")/\.setStatus(Call\.CallStatus\.CONNECTED)/g' \
  -e 's/\.setStatus("COMPLETED")/\.setStatus(Call\.CallStatus\.COMPLETED)/g' \
  -e 's/\.setStatus("FAILED")/\.setStatus(Call\.CallStatus\.FAILED)/g' \
  -e 's/\.setStatus("ABANDONED")/\.setStatus(Call\.CallStatus\.ABANDONED)/g' \
  -e 's/"INITIATED")/Call\.CallStatus\.INITIATED)/g' \
  -e 's/"DIALING")/Call\.CallStatus\.DIALING)/g' \
  -e 's/"RINGING")/Call\.CallStatus\.RINGING)/g' \
  -e 's/"ANSWERED")/Call\.CallStatus\.ANSWERED)/g' \
  -e 's/"CONNECTED")/Call\.CallStatus\.CONNECTED)/g' \
  -e 's/"COMPLETED")/Call\.CallStatus\.COMPLETED)/g' \
  -e 's/"FAILED")/Call\.CallStatus\.FAILED)/g' \
  -e 's/"ABANDONED")/Call\.CallStatus\.ABANDONED)/g' \
  {} \;

# Corregir CampaignStatus enum
find src/main/java -type f -name "*.java" -exec sed -i \
  -e 's/campaign\.setStatus("ACTIVE")/campaign\.setStatus(Campaign\.CampaignStatus\.ACTIVE)/g' \
  -e 's/campaign\.setStatus("PAUSED")/campaign\.setStatus(Campaign\.CampaignStatus\.PAUSED)/g' \
  -e 's/campaign\.setStatus("COMPLETED")/campaign\.setStatus(Campaign\.CampaignStatus\.COMPLETED)/g' \
  -e 's/campaign\.setStatus("DRAFT")/campaign\.setStatus(Campaign\.CampaignStatus\.DRAFT)/g' \
  {} \;

# Corregir ContactStatus enum
find src/main/java -type f -name "*.java" -exec sed -i \
  -e 's/contact\.setStatus("PENDING")/contact\.setStatus(Contact\.ContactStatus\.PENDING)/g' \
  -e 's/contact\.setStatus("CONTACTED")/contact\.setStatus(Contact\.ContactStatus\.CONTACTED)/g' \
  -e 's/contact\.setStatus("NO_ANSWER")/contact\.setStatus(Contact\.ContactStatus\.NO_ANSWER)/g' \
  -e 's/contact\.setStatus("BUSY")/contact\.setStatus(Contact\.ContactStatus\.BUSY)/g' \
  -e 's/contact\.setStatus("INVALID")/contact\.setStatus(Contact\.ContactStatus\.INVALID)/g' \
  {} \;

# Corregir AgentStatus enum
find src/main/java -type f -name "*.java" -exec sed -i \
  -e 's/setStatus("AVAILABLE")/setStatus(AgentStatus\.Status\.AVAILABLE)/g' \
  -e 's/setStatus("BUSY")/setStatus(AgentStatus\.Status\.BUSY)/g' \
  -e 's/setStatus("OFFLINE")/setStatus(AgentStatus\.Status\.OFFLINE)/g' \
  -e 's/setStatus("BREAK")/setStatus(AgentStatus\.Status\.BREAK)/g' \
  -e 's/setStatus("AFTER_CALL_WORK")/setStatus(AgentStatus\.Status\.AFTER_CALL_WORK)/g' \
  {} \;

echo "Correcciones de enum completadas"
