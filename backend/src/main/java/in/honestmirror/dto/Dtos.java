package in.honestmirror.dto;
import jakarta.validation.constraints.*;
import java.util.*;
public class Dtos {
 public record CreateMirrorRequest(@NotBlank @Size(max=60) String displayName,@Size(max=8) List<@NotBlank String> questionCodes) {}
 public record MirrorCreated(UUID id,String slug,String claimToken,String secretCode) {}
 public record SubmitResponseRequest(String respondentName,@NotNull @Size(max=20) List<Answer> answers,@Size(max=64) String fingerprint){}
 public record Answer(@NotBlank String questionCode,@Size(max=1000) String answerText){}
 public record VerifyPaymentRequest(@NotBlank String razorpayOrderId,@NotBlank String razorpayPaymentId,@NotBlank String razorpaySignature){}
 public record CampaignStatus(String state,boolean acceptsMirrors,boolean acceptsResponses,boolean acceptsPayments){}
 public record QuestionAnswerView(UUID questionId,String question,String answer){}
 public record ResponseView(UUID responseId,List<QuestionAnswerView> answers){}
 public record DashboardResponse(long totalResponses,long unlockedResponses,List<String> freeResponses,List<ResponseView> responseCards){}
 public record AbuseReportRequest(@NotBlank @Size(max=100) String mirrorSlug,@NotBlank @Size(max=4000) String reason){}
 public record PrivateDashboardResponse(boolean unlocked,String mirrorSlug,long responseCount,List<String> answers,boolean testMirror,List<ResponseView> responseCards){}
 public record SecretCodeRequest(@NotBlank @Size(max=128) String secretCode){}
}
