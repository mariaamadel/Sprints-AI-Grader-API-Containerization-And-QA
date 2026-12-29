import os, textwrap
from PIL import Image, ImageDraw, ImageFont
W,H = 1920,1080
BG=(18,20,24); FG=(230,232,236); GREEN=(126,231,135); AMBER=(255,196,84); GREY=(150,155,165)
def font(size,bold=False,mono=False):
    p = "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf" if mono else ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
    return ImageFont.truetype(p,size) if os.path.exists(p) else ImageFont.load_default()
F_TITLE=font(54,bold=True); F_SUB=font(30); F_MONO=font(26,mono=True); F_CAP=font(24)
def screen(title, lines, seconds, caption="", mono=True, color=FG):
    img=Image.new("RGB",(W,H),BG); d=ImageDraw.Draw(img)
    d.rectangle([0,0,W,10], fill=(13,71,161))
    d.text((80,60), title, font=F_TITLE, fill=(255,255,255))
    y=160; f=F_MONO if mono else F_SUB
    for ln in lines:
        for wrapped in (textwrap.wrap(ln, width=96 if mono else 108) or [""]):
            if y>H-140: break
            d.text((80,y), wrapped, font=f, fill=color); y += 34 if mono else 46
    if caption:
        d.rectangle([0,H-90,W,H], fill=(28,31,36)); d.text((80,H-62), caption, font=F_CAP, fill=AMBER)
    return (img, seconds)

frames=[]
img=Image.new("RGB",(W,H),BG); d=ImageDraw.Draw(img)
d.rectangle([0,0,W,10], fill=(13,71,161))
d.text((110,380),"Sprints AI Grader v2", font=font(88,bold=True), fill=(255,255,255))
d.text((110,500),"Containerisation and automated testing handover", font=font(40), fill=(200,205,215))
d.text((110,600),"Walkthrough of what was built and what was actually run", font=font(32), fill=AMBER)
d.text((110,700),"30 December 2026", font=font(28), fill=GREY)
frames.append((img,12))
frames.append(screen("1. The delivered tree",[
 "Sprints_Capstone_Delivery/",
 "  app/                     Spring Boot 3 service, Dockerfile, start_grader.sh",
 "  testing/postman/         collection + Dev, Staging, Prod environments",
 "  testing/rest-assured/    BDD suite + 50-payload data-driven suite",
 "  stand-in/                Node service with the identical contract",
 "  evidence/                real captured output",
 "  scripts/                 capture scripts",
 "  docs/                    report PDF, deck",
 "  README.md"],12,"Source layout, exactly the submission tree the brief names"))
frames.append(screen("2. Health check, real output",[
 "$ curl -s http://localhost:18080/health",
 '{"status":"UP","service":"sprints-ai-grader","version":"2.0.0-standin",',
 ' "uptime_seconds":2}',"","HTTP 200 in 0.004947s"],11,"Captured from the running stand-in, not typed by hand",color=GREEN))
frames.append(screen("3. Grading a real submission",[
 '$ curl -X POST /api/v1/grade -H "Authorization: Bearer <token>" -d @submission.json',
 '{"student_id":"SPR-10001","assignment_id":"ASG-HW-01","score":55,"max_score":100,',
 ' "passed":false,"engine":"rule-based-stand-in",',
 ' "feedback":{"summary":"Submission scores 55 of 100, below the pass mark of 60.",',
 '   "strengths":["Defines a class or a function","Produces output",',
 '                 "Body is at least 80 characters"],',
 '   "improvements":["Uses a loop or a conditional","Contains at least one comment",',
 '                   "Handles an error path","Has a named method ..."],',
 '   "language":"java","checks":[ ... 7 scored rules ... ]}}',"",
 "HTTP 200 in 0.001378s"],18,"Score plus the nested feedback object the brief asks for",color=GREEN))
frames.append(screen("4. Validation and auth",[
 '$ curl -X POST /api/v1/grade -d \'{"student_id":"SPR-10001"}\'',
 '{"error":"VALIDATION_ERROR","message":"One or more required fields are missing or invalid",',
 ' "details":[{"field":"assignment_id","issue":"is required"},',
 '            {"field":"language","issue":"is required"},',
 '            {"field":"code_snippet","issue":"is required"}]}',
 "HTTP 400 in 0.000620s","",
 "$ curl -X POST /api/v1/grade   (no Authorization header)",
 '{"error":"UNAUTHORIZED","message":"A bearer token is required."}',
 "HTTP 401 in 0.000723s"],16,"400 names every missing field; 401 without a token",color=GREEN))
frames.append(screen("5. The 50-payload run",[
 "$ bash scripts/capture_local_evidence.sh","","### all 50 payloads",
 "graded=50 failed=0 max_ms=2.3 mean_ms=0.7 total_s=0.04","",
 "First attempt, before the fix:",
 "graded=40 failed=10   <- the ten cpp submissions, rejected by a three-language validator"],15,"Real run, including the defect it exposed",color=GREEN))
frames.append(screen("6. The container definition",[
 "FROM maven:3.9-eclipse-temurin-17 AS build","COPY pom.xml .",
 "RUN mvn -B -q dependency:go-offline","COPY src ./src",
 "RUN mvn -B -q clean package -DskipTests","",
 "FROM eclipse-temurin:17-jre-alpine AS runtime",
 "RUN addgroup -S spring && adduser -S spring -G spring",
 "ENV SPRING_PROFILES_ACTIVE=prod","EXPOSE 8080","USER spring:spring",
 "HEALTHCHECK --interval=30s --timeout=3s --start-period=15s --retries=3 \\",
 "  CMD wget -qO- http://127.0.0.1:8080/health || exit 1"],18,"Multi-stage, non-root, port 8080, health check on the service itself"))
frames.append(screen("7. The REST Assured suite",[
 "@Test","void missingFieldsReturnBadRequest() {",
 "    given()",
 '        .header("Authorization", "Bearer " + TOKEN)',
 "        .contentType(ContentType.JSON)",
 '        .body("{\\"student_id\\":\\"SPR-10001\\"}")',
 "    .when().post(\"/api/v1/grade\")",
 "    .then().statusCode(400)",
 '        .body("error", equalTo("VALIDATION_ERROR"))',
 '        .body("details.field", hasItems("assignment_id","language","code_snippet"));',
 "}","",
 "// plus a data-driven suite that posts all 50 starter submissions"],20,"BDD style, pseudocode above the assertions as the brief asked"))
frames.append(screen("8. Postman",[
 "Collection: Health + Grade folders",
 "Environments: Dev, Staging, Prod  ({{baseUrl}}, {{auth_token}})",
 "",
 "Pre-request script (collection level):",
 "  const header  = { alg: 'HS256', typ: 'JWT' };",
 "  const payload = { sub: 'sprints-qa', role: 'qa', iat: ... };",
 "  pm.environment.set('auth_token', b64url(header)+'.'+b64url(payload)+'.mock-signature');",
 "",
 "Tests: 200 + score 0..100 + nested feedback, response time under 800ms,",
 "       400 VALIDATION_ERROR, 401 UNAUTHORIZED"],18,"No hard-coded tokens or URLs anywhere"))
frames.append(screen("9. What was NOT run here",[
 "No container runtime on this machine:  docker / podman / buildah / nerdctl all absent",
 "No javac, no Maven:  the Spring Boot service and the REST Assured suite are source only","",
 "So this machine did not build an image, did not start a container,",
 "and did not execute REST Assured. None of those is claimed anywhere",
 "in the report, the deck or this video.","",
 "scripts/capture_on_your_machine.sh runs all three and writes one log",
 "you can attach to the report."],17,"Stated plainly, because a reviewer will check",color=AMBER))
frames.append(screen("10. Next steps",[
 "1. Run scripts/capture_on_your_machine.sh with Docker Desktop and JDK 17",
 "2. Re-check the 250MB image bar and the 15 second healthy boot",
 "3. Replace the mock token filter with the client identity provider",
 "4. Add a ramp test for the 5,000-learner load before launch"],13,"Handover",mono=False))

os.makedirs('/tmp/vid',exist_ok=True); lines=[]
for i,(im,secs) in enumerate(frames):
    p=f"/tmp/vid/f{i:03d}.png"; im.save(p); lines.append(f"file '{p}'"); lines.append(f"duration {secs}")
lines.append(f"file '/tmp/vid/f{len(frames)-1:03d}.png'")
open('/tmp/vid/list.txt','w').write("\n".join(lines)+"\n")
print("frames",len(frames),"seconds",sum(s for _,s in frames))
