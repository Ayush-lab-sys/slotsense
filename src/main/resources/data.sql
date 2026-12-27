INSERT IGNORE INTO product (id, sku, name, category) VALUES
(1,'SKU-001','USB Cable','accessory'),(2,'SKU-002','Mouse','computer'),(3,'SKU-003','Keyboard','computer'),
(4,'SKU-004','Charger','accessory'),(5,'SKU-005','Webcam','computer'),(6,'SKU-006','Power Bank','accessory');
INSERT IGNORE INTO bin (id, code, row_no, col_no, distance) VALUES
(1,'A1',1,1,2),(2,'A2',1,2,4),(3,'B1',2,1,6),(4,'B2',2,2,8),(5,'C1',3,1,10),(6,'C2',3,2,12);
INSERT IGNORE INTO stock (product_id, bin_id, quantity) VALUES
(1,6,5000),(2,2,5000),(3,1,5000),(4,5,5000),(5,3,5000);
INSERT INTO pallet (lpn, product_id, bin_id, quantity)
SELECT CONCAT('LPN-I', id), product_id, bin_id, quantity FROM stock
WHERE quantity > 0 AND NOT EXISTS (SELECT 1 FROM pallet);
