# Sprints AI Grader API Containerization And QA

Two-week capstone delivery for Elena Rostova (Release Manager, Sprints). The brief asked for a
containerised Java grading API, a Postman collection, a REST Assured suite, a written handover
report, an 8 to 10 slide deck and a 3 to 5 minute demo.

## What is in here

```
Sprints_Capstone_Delivery/
├── app/                     Spring Boot 3 service, multi-stage Dockerfile, start_grader.sh
├── testing/postman/         Collection plus Dev, Staging and Prod environments
├── testing/rest-assured/    BDD suite and 50-payload data-driven suite
├── stand-in/                Node service that runs the same contract on this machine
├── evidence/                Real captured output from the stand-in run
├── scripts/                 Capture scripts for this machine and for a machine with Docker
├── docs/                    Report PDF, presentation deck, client starter assets
└── README.md
```

## Read this before you judge the evidence

The machine this was built on has a Java 11 runtime but **no `javac`, no Maven and no container
runtime** (no Docker, Podman, Buildah or nerdctl). That has one consequence and it is stated in
the report, the deck and the demo as well as here:

* `app/` is **source only**. It has never been compiled, built or started on this machine.
* `testing/rest-assured/` is **source only**. REST Assured is a Java library and cannot run without
  a JDK and Maven.
* The Postman collection is real and importable, but Postman itself is not installed here, so the
  collection was not executed by Postman on this machine.
* The **real execution evidence** in `evidence/local_run.txt` comes from `stand-in/server.js`, a Node
  service that implements the same contract: `/health`, `/api/v1/grade`, the same validation rules,
  the same response shape and the same 401 on a missing bearer token. It is a stand-in for the
  transport and validation layer, not for the client's AI model, and every response it returns says
  `"engine": "rule-based-stand-in"` so nobody can mistake it for the model.

Nothing in the report, deck or demo claims a build, a container or a REST Assured run that did not
happen on the machine that produced it.

## Running it on a machine that has Docker and a JDK

```bash
# 1. the API in a container, with health checking
cd app
./start_grader.sh

# 2. the REST Assured suite against it
cd ../testing/rest-assured
mvn test

# 3. the Postman collection, headless
npx newman run ../postman/Sprints_Grader.postman_collection.json \
  -e ../postman/Sprints_Environments.postman_environment.json

# or import both Postman files into the Postman app and run the collection with the Dev environment
```

`scripts/capture_on_your_machine.sh` runs all three in order and writes one log you can paste into
the report's evidence section.

## The contract

`GET /health` returns `200` with `{"status":"UP","service":"sprints-ai-grader","version":"2.0.0"}`.

`POST /api/v1/grade` needs `Authorization: Bearer <token>` and a JSON body with `student_id`,
`assignment_id`, `language` and `code_snippet`. It returns `200` with `score`, `max_score`, `passed`,
`engine`, `graded_at` and a nested `feedback` object holding `summary`, `strengths`, `improvements`
and the seven scored `checks`. A missing field returns `400` with `error: VALIDATION_ERROR` and a
`details` array naming each field. A missing token returns `401` with `error: UNAUTHORIZED`.

The four languages in the starter dataset are java, python, javascript and cpp. The first run of the
stand-in rejected the ten cpp submissions because the validator only allowed three languages; that
defect is recorded in the evidence file and in the report, and the fix is in the code.

## What the scoring does

The production engine is the client's AI model and is not part of this handover. Both the Java
service and the Node stand-in implement a deterministic seven-rule scorer (structure, output,
control flow, comments, substance, error handling, decomposition) totalling 100 points with a pass
mark of 60. It is there so the transport, the validation and the response shape can be tested end to
end. It is not a model and does not pretend to be one.
