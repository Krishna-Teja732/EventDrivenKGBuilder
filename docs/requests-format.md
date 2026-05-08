1. Creating/Deleting a switch
```sh
curl -v -X "POST" --url "http://localhost:8080/openflow13/1"
curl -v -X "DELETE" --url "http://localhost:8080/openflow13/1"
```


2. Creating a flow rule
example 1: 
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

3. Deleting a flow rule
```sh
curl -v -X "DELETE" --url "http://localhost:8080/openflow13/1/flowrule" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "priority": 1,
    "oxm_fields": {
        "in_port": 2,
        "eth_dst": "00:00:00:00:00:02"
    },
    "instructions": []
}'
```

body format for deleting flow rule using flow rule ID
```sh
{
    "priority": 65535,
    "oxm_fields": {"eth_type": 35020},
    "instructions": [
        {
            "OFPInstructionActions": {
                "actions": [
                    {
                        "OFPActionOutput": {
                            "port": 4294967293,
                            "type": 0,
                        }
                    }
                ],
                "len": 24,
                "type": 4,
            }
        }
    ],
}
```

4. Creating/Deleing link
http method: post/delete
url: http://localhost:8080/openflow13/links
body format
```sh
{
    'src': {
        'dpid': 29, 
        'port_no': 6
    }, 
    'dst': {
        'dpid': 31, 
        'port_no': 4
    }
}
```

5. Creating hosts
http method: post
url: http://localhost:8080/openflow13/hosts
body format
```sh
{
    'mac': '00:00:00:00:00:01', 
    'port': {
        'dpid': 31, 
        'port_no': 6
    }
}
```
