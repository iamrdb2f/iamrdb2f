# Can a rejected request still change the data?

[Java test](CountryDuplicateTest.java) · [Country API](https://github.com/iamrdb2f/REST-SOAP-WEBAPP/blob/e748ae0c690d4d004c5ee85b7bab6ebfbf28b723/server.js#L25-L115)

The country API matches names without regard to case. A second request for the same country should fail, even if the spelling changes from `Testland` to `TESTLAND`. A second capital makes an accidental overwrite easy to spot.

| Step | Expected result |
| --- | --- |
| Read the collection and look up a unique test name | Empty list and `404` for the lookup |
| Create the country with capital `North` | `201`, then `200` with the original name and capital |
| Submit the uppercase name with capital `South` | `409` |
| Read the uppercase name and the full list | Both are unchanged from the first successful read |
| Delete the fixture and look it up again | `200` on deletion, then `404` and an empty list |

The record lookup catches an overwrite. The collection check also catches a second row hidden by a lookup that returns the first match.

## Run locally

Use a JDK 17 or newer, Node.js, npm and Git. Use a fresh directory for the server, with port 3000 free. The server writes a local JSON file. The test only targets `127.0.0.1` and stops before writing if the list is not empty.

In one terminal, start the REST service from the revision linked above.

```sh
git clone https://github.com/iamrdb2f/REST-SOAP-WEBAPP.git country-api-demo
cd country-api-demo
git checkout --detach e748ae0c690d4d004c5ee85b7bab6ebfbf28b723
npm ci --ignore-scripts
node server.js
```

In a second terminal, run the Java source from a local copy of this profile repository.

```sh
git clone https://github.com/iamrdb2f/iamrdb2f.git qa-profile
cd qa-profile/examples/country-api
java CountryDuplicateTest.java
```

A successful run prints `PASS` and exits with code 0. Stop the server with Ctrl+C when finished.

## Scope

The example uses a unique name and deletes its fixture in a `finally` block. It compares responses from the same deterministic JSON serializer. If the service starts reordering fields or adding timestamps, compare parsed fields instead. This test covers sequential requests against an isolated local instance. Concurrency needs a separate test.
