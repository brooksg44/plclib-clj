#!/bin/bash
# Launcher script for plclib-clj Ladder Logic Editor

echo "Starting plclib-clj Ladder Logic Editor..."
echo "========================================="
echo ""
echo "Controls:"
echo "  - Click toolbar buttons to select elements"
echo "  - Click canvas to place elements"
echo "  - Click elements to select and edit properties"
echo "  - Use File menu to save/load/export"
echo ""

lein run -m plclib-clj.gui.core
