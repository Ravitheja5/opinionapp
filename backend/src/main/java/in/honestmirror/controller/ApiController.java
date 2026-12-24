package in.honestmirror.controller;
import in.honestmirror.dto.Dtos.*;
import in.honestmirror.service.HonestMirrorService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api")
public class ApiController {
 private final HonestMirrorService service;
 public ApiController(HonestMirrorService service){this.service=service;}
 @GetMapping("/campaign") public CampaignStatus campaign(){return service.campaign();}
 @PostMapping("/mirrors") public ResponseEntity<MirrorCreated> create(@Valid @RequestBody CreateMirrorRequest r){return ResponseEntity.status(201).body(service.create(r));}
 @GetMapping("/mirrors/{slug}") public Map<String,Object> mirror(@PathVariable String slug){return service.getMirror(slug);}
 @PostMapping("/mirrors/{slug}/responses") public ResponseEntity<Void> response(@PathVariable String slug,@Valid @RequestBody SubmitResponseRequest r){service.submit(slug,r);return ResponseEntity.accepted().build();}
 @GetMapping("/mirrors/{slug}/dashboard") public DashboardResponse dashboard(@PathVariable String slug,@RequestHeader(value="X-Mirror-Claim-Token",required=false) String claimToken){
  if(claimToken==null||claimToken.isBlank()) throw new SecurityException("Claim token required");
  return service.dashboard(slug,claimToken);
 }
 @GetMapping("/private/dashboard")
 public PrivateDashboardResponse privateDashboard(@RequestHeader(value="Authorization",required=false) String authorization){
  if(authorization==null||!authorization.startsWith("Bearer ")) throw new SecurityException("Private link required");
  return service.privateDashboard(authorization.substring(7).trim());
 }
 @PostMapping("/private/dashboard/access")
 public ResponseEntity<?> secretCodeAccess(@Valid @RequestBody SecretCodeRequest request){
  try{return ResponseEntity.ok(service.privateDashboard(request.secretCode()));}
  catch(SecurityException exception){return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","Invalid Secret Code. Please try again."));}
 }
 @PostMapping("/reports") public ResponseEntity<Void> report(@Valid @RequestBody AbuseReportRequest r){service.report(r);return ResponseEntity.accepted().build();}
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<Map<String,String>> bad(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("error",e.getMessage()));}
 @ExceptionHandler(IllegalStateException.class) public ResponseEntity<Map<String,String>> closed(IllegalStateException e){return ResponseEntity.status(409).body(Map.of("error",e.getMessage()));}
}
