#!/bin/bash

# WildFly JMS Queue Configuration Script
# This script creates the required JMS queue in WildFly

echo "Configuring JMS Queue in WildFly..."

# WildFly CLI commands
WILDFLY_HOME=${WILDFLY_HOME:-/opt/wildfly}
JBOSS_CLI=$WILDFLY_HOME/bin/jboss-cli.sh

# Start WildFly CLI in embedded mode or connect to running instance
$JBOSS_CLI --connect << EOF

# Create JMS Queue
/subsystem=messaging-activemq/server=default/jms-queue=TransferNotificationQueue:add(entries=["java:/jms/queue/TransferNotificationQueue","java:jboss/exported/jms/queue/TransferNotificationQueue"])

# Verify queue creation
/subsystem=messaging-activemq/server=default/jms-queue=TransferNotificationQueue:read-resource

# Reload server (optional, may not be needed)
# :reload

exit
EOF

echo "JMS Queue configuration completed!"
echo ""
echo "Queue Details:"
echo "  Queue Name: TransferNotificationQueue"
echo "  JNDI Names:"
echo "    - java:/jms/queue/TransferNotificationQueue"
echo "    - java:jboss/exported/jms/queue/TransferNotificationQueue"
echo ""
echo "To verify, check WildFly Admin Console:"
echo "  http://localhost:9990/console"
echo "  Navigate to: Runtime > Messaging (ActiveMQ) > default > Destinations"
