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

## While the API is stopping or the triplestore is unreachable

`/health` keeps answering while the API stops and drains its running requests, and while it cannot reach the
triplestore, even though every other request is then refused with `503` (see
[Service Unavailable](../service-unavailable.md)). An unreachable triplestore does not make `/health` unhealthy:
restarting the API would not bring the triplestore back.
