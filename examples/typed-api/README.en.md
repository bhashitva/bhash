<a id="प्रकारयुक्त-कार्य-api-typed-task-api"></a>

# Typed Task API

[हिन्दी संस्करण](README.md)

This example generates Bhash records, JSON readers/writers, route registration and [OpenAPI documentation](openapi.json) from one [contract](schema.json). The HTTP service and integration tests use the same router. Start with SQLite and run the same service with PostgreSQL.

The [tutorial](../../tutorial/typed-api/README.en.md) includes execution commands, sample requests, tests and an exercise in changing the contract.

| Package | Role |
| --- | --- |
| [contract](contract/bhash.project) | Versioned source package for records and JSON validation |
| [service](service/bhash.project) | HTTP routes, SQL, provider configuration and migrations |
| [app](app/bhash.project) | Server entry point |
| [routes.test](routes.test/bhash.project) | Integration tests against SQLite or a separate PostgreSQL test database |
| [model-demo](model-demo/bhash.project) | JSON record example for JVM, .NET, native and browser WebAssembly |

Generated files and lockfiles are committed. Ordinary builds need no Python. Run `generate.py` with Python 3.10+ after changing the contract. `verify.py` runs HTTP and integration tests.
