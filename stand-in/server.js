/*
 * Sprints AI Grader v2 - runnable stand-in.
 *
 * WHY THIS FILE EXISTS
 * The delivered application is the Spring Boot service in ../app. This machine has a
 * Java 11 runtime but no javac and no Maven, so the Spring Boot service cannot be
 * compiled or started here. This file reproduces the same contract in Node so that the
 * test suites and the evidence captures can be run for real instead of being described.
 *
 * It is a stand-in for the transport and validation layer only. The scoring rule below is
 * a deterministic rule-based scorer, not the client's AI model, and it says so in every
 * response body it returns ("engine": "rule-based-stand-in").
 */
const http = require('http');

const PORT = process.env.PORT || 8080;
const MAX_SCORE = 100;
const LANGUAGES = ['java', 'python', 'javascript', 'cpp'];

function checksFor(code, language) {
  const c = code || '';
  const lower = c.toLowerCase();
  const checks = [];

  checks.push({
    id: 'structure',
    description: 'Defines a class or a function',
    points_possible: 20,
    passed: /class\s+\w+|def\s+\w+\s*\(|function\s+\w+\s*\(|=>/.test(c),
  });
  checks.push({
    id: 'output',
    description: 'Produces output',
    points_possible: 20,
    passed: /system\.out\.print|console\.log|print\s*\(|cout\s*<</.test(lower),
  });
  checks.push({
    id: 'control_flow',
    description: 'Uses a loop or a conditional',
    points_possible: 15,
    passed: /\bfor\s*\(|\bwhile\s*\(|\bif\s*\(|\bfor\s+\w+\s+in\b|\bif\s+.*:/.test(c),
  });
  checks.push({
    id: 'comments',
    description: 'Contains at least one comment',
    points_possible: 10,
    passed: /\/\/|#\s|\/\*/.test(c),
  });
  checks.push({
    id: 'substance',
    description: 'Body is at least 80 characters',
    points_possible: 15,
    passed: c.trim().length >= 80,
  });
  checks.push({
    id: 'error_handling',
    description: 'Handles an error path',
    points_possible: 10,
    passed: /try\s*\{|catch\s*\(|except\s|throw\s/.test(c),
  });
  checks.push({
    id: 'decomposition',
    description: 'Has a named method or function beyond the entry point',
    points_possible: 10,
    passed: (c.match(/def\s+\w+\s*\(|function\s+\w+\s*\(|(public|private|static)\s+[\w<>\[\]]+\s+\w+\s*\(/g) || []).length > 1,
  });

  for (const ch of checks) {
    ch.points_awarded = ch.passed ? ch.points_possible : 0;
    ch.language = language;
  }
  return checks;
}

function grade(payload) {
  const checks = checksFor(payload.code_snippet, payload.language);
  const score = checks.reduce((sum, c) => sum + c.points_awarded, 0);
  const strengths = checks.filter((c) => c.passed).map((c) => c.description);
  const improvements = checks.filter((c) => !c.passed).map((c) => c.description);

  return {
    student_id: payload.student_id,
    assignment_id: payload.assignment_id,
    score,
    max_score: MAX_SCORE,
    passed: score >= 60,
    engine: 'rule-based-stand-in',
    feedback: {
      summary:
        score >= 60
          ? `Submission meets the pass mark with ${score} of ${MAX_SCORE}.`
          : `Submission scores ${score} of ${MAX_SCORE}, below the pass mark of 60.`,
      strengths,
      improvements,
      language: payload.language,
      checks,
    },
    graded_at: new Date().toISOString(),
  };
}

function validate(body) {
  const details = [];
  for (const field of ['student_id', 'assignment_id', 'language', 'code_snippet']) {
    if (body[field] === undefined || body[field] === null || String(body[field]).trim() === '') {
      details.push({ field, issue: 'is required' });
    }
  }
  if (body.language && !LANGUAGES.includes(String(body.language).toLowerCase())) {
    details.push({ field: 'language', issue: `must be one of ${LANGUAGES.join(', ')}` });
  }
  return details;
}

function send(res, status, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(status, {
    'Content-Type': 'application/json',
    'Content-Length': Buffer.byteLength(body),
  });
  res.end(body);
}

const server = http.createServer((req, res) => {
  const url = req.url.split('?')[0];

  if (req.method === 'GET' && url === '/health') {
    return send(res, 200, {
      status: 'UP',
      service: 'sprints-ai-grader',
      version: '2.0.0-standin',
      uptime_seconds: Math.round(process.uptime()),
    });
  }

  if (req.method === 'POST' && url === '/api/v1/grade') {
    const auth = req.headers['authorization'] || '';
    if (!/^Bearer\s+\S+$/.test(auth)) {
      return send(res, 401, {
        error: 'UNAUTHORIZED',
        message: 'A bearer token is required. The Postman pre-request script generates one.',
      });
    }
    let raw = '';
    req.on('data', (chunk) => {
      raw += chunk;
      if (raw.length > 1e6) req.destroy();
    });
    req.on('end', () => {
      let body;
      try {
        body = raw ? JSON.parse(raw) : {};
      } catch (e) {
        return send(res, 400, {
          error: 'VALIDATION_ERROR',
          message: 'Request body is not valid JSON',
          details: [{ field: 'body', issue: 'must be valid JSON' }],
        });
      }
      const details = validate(body);
      if (details.length) {
        return send(res, 400, {
          error: 'VALIDATION_ERROR',
          message: 'One or more required fields are missing or invalid',
          details,
        });
      }
      return send(res, 200, grade(body));
    });
    return;
  }

  return send(res, 404, { error: 'NOT_FOUND', message: `No route for ${req.method} ${url}` });
});

server.listen(PORT, () => {
  console.log(`sprints-ai-grader stand-in listening on ${PORT}`);
});
