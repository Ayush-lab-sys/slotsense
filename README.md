# Warehouse Management System with Smart Slotting

SKU and LPN (pallet) level tracking: receiving, putaway, picking and pallet moves.

Learns from order history and recommends moving stock only when the saving beats the moving cost.

## Features
Stock receiving, order pick lists with row locking, heatmap, bought-together pairs (lift),
behaviour labels, recency-weighted demand, move-or-stay rule, strategy simulator, cold start by category.

## Run
JDK 17+, MySQL. Set DB_USER and DB_PASSWORD if not `root`. Run SlotSenseApplication,
open /insights.html and click "Load demo history".

## Limitations
Uses the database slotsense_v2. One product per bin; no bin capacity or route planning.
Pairs are reported but not yet used by the move rule. Thresholds are tunable guesses.
Demo data is made up.
