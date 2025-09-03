### 1. Wrong login
```
curl -i -X POST http://localhost:8080/login \
-H "Content-Type: application/json" \
-d '{"username":"admin","password":"wrong"}'
```
### 2. Correct login (extract token with jq)

``` 
TOKEN=$(curl -s -X POST http://localhost:8080/login \
-H "Content-Type: application/json" \
-d '{"username":"admin","password":"password123"}' | jq -r .token)
echo "TOKEN=$TOKEN"
```

### 3. Validate token
```
curl -i http://localhost:8080/auth \
-H "Authorization: Bearer $TOKEN"
```

### 4. Logout
```
curl -i -X POST http://localhost:8080/logout \
-H "Authorization: Bearer $TOKEN"
```

### 5. Try auth again (should fail)
```
curl -i http://localhost:8080/auth \
-H "Authorization: Bearer $TOKEN"
```
