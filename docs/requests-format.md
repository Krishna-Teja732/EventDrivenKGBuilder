1. Creating/Deleting a forwarding device
```sh
curl -v -X "POST" --url "http://localhost:8080/openflow13/1"
curl -v -X "DELETE" --url "http://localhost:8080/openflow13/1"
```


2. Creating/Deleting a flow rule
- For delete, replace POST with DELETE
```sh
curl -v -X "POST" --url "http://localhost:8080/openflow13/1/flowrule" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "priority": 1,
    "oxm_fields": {
        "in_port": 2,
        "eth_dst": "00:00:00:00:00:02"
    },
    "instructions": [
        {
            "OFPInstructionActions": {
                "actions": [
                    {
                        "OFPActionOutput": {
                            "port": 3,
                            "type": 0
                        }
                    }
                ],
                "type": 4
            }
        }
    ]
}'
```

4. Creating/Deleing link
- For delete, replace POST with DELETE
```sh
curl -v -X "POST" --url "http://localhost:8080/openflow13/links" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "src": {
        "dpid": 1, 
        "port_no": 6
    }, 
    "dst": {
        "dpid": 2, 
        "port_no": 4
    }
}'
```

5. Creating hosts
```sh
curl -v -X "POST" --url "http://localhost:8080/openflow13/hosts" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "mac": "00:00:00:00:00:01",
    "port": {
        "dpid": 1,
        "port_no": 6
    }
}'
```
