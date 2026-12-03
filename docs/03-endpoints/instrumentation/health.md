# Health

The health endpoint provides information about the health state of the dsp-stack.


## Example request

`GET /health`


## Example response

```json
{
    "name":"AppState",
    "message" : "Application is healthy",
    "severity":"non fatal",
    "status":"healthy"
}
```

## While the API is stopping

`/health` keeps answering while the API stops and drains its running requests, even though every other request is
then refused with `503` (see [Service Unavailable](../service-unavailable.md)).
