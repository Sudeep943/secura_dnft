package com.secura.dnft.controller;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.secura.dnft.dao.DueAmountDetailsRepository;
import com.secura.dnft.dao.FlatRepository;
import com.secura.dnft.entity.DueAmountDetailsEntity;
import com.secura.dnft.entity.Flat;
import com.secura.dnft.entity.Profile;
import com.secura.dnft.generic.bean.AtomTransactionResponse;
import com.secura.dnft.generic.bean.AtomTransactionResponse.PayDetails;
import com.secura.dnft.generic.bean.ErrorMessage;
import com.secura.dnft.generic.bean.ErrorMessageCode;
import com.secura.dnft.generic.bean.SecuraConstants;
import com.secura.dnft.generic.bean.SuccessMessage;
import com.secura.dnft.generic.bean.SuccessMessageCode;
import com.secura.dnft.interfaceservice.CreditNoteInterface;
import com.secura.dnft.interfaceservice.ThirdPartyPaymentGayeway;
import com.secura.dnft.request.response.ActionTransactionReviewWorkListRequest;
import com.secura.dnft.request.response.CreateOtpRequest;
import com.secura.dnft.request.response.CreateOtpResponse;
import com.secura.dnft.request.response.CreateOtpResponsePublicAPI;
import com.secura.dnft.request.response.CreateReceiptResponse;
import com.secura.dnft.request.response.CreditNoteAvailableRequest;
import com.secura.dnft.request.response.CreditNoteAvailableResponse;
import com.secura.dnft.request.response.GenerateReceiptRequest;
import com.secura.dnft.request.response.GenericHeader;
import com.secura.dnft.request.response.GenericResponse;
import com.secura.dnft.request.response.GetAllFlatsRequest;
import com.secura.dnft.request.response.GetAllFlatsResponse;
import com.secura.dnft.request.response.GetDueAmountForFlatRequest;
import com.secura.dnft.request.response.GetDueAmountForFlatResponse;
import com.secura.dnft.request.response.GetOwnerRequest;
import com.secura.dnft.request.response.GetOwnerResponse;
import com.secura.dnft.request.response.GetTransactionRequest;
import com.secura.dnft.request.response.GetTransactionResponse;
import com.secura.dnft.request.response.PayDueRequest;
import com.secura.dnft.request.response.PayDueResponse;
import com.secura.dnft.request.response.PaymentGayewayOrderRequest;
import com.secura.dnft.request.response.PaymentGayewayOrderResponse;
import com.secura.dnft.request.response.PaymentGayewayOrderVerificationRequest;
import com.secura.dnft.request.response.PaymentGayewayOrderVerificationResponse;
import com.secura.dnft.request.response.PaymentGayewayPayOrderRequest;
import com.secura.dnft.request.response.PaymentGayewayPayOrderResponse;
import com.secura.dnft.request.response.PaymentGayewayPaymentDetailRequest;
import com.secura.dnft.request.response.PaymentGayewayPaymentDetailResponse;
import com.secura.dnft.request.response.PaymentGayewayProcessRefundRequest;
import com.secura.dnft.request.response.PaymentGayewayProcessRefundResponse;
import com.secura.dnft.request.response.PaymentTenderData;
import com.secura.dnft.request.response.RejectTransactionWorkListRequest;
import com.secura.dnft.request.response.TransactionResponseItem;
import com.secura.dnft.request.response.ValidateOtpRequest;
import com.secura.dnft.request.response.ValidateOtpResponse;
import com.secura.dnft.request.response.ValidatePriorDuePaymnentRequest;
import com.secura.dnft.request.response.ViewCreditNoteDetailsRequest;
import com.secura.dnft.request.response.ViewCreditNoteDetailsResponse;
import com.secura.dnft.security.BusinessException;
import com.secura.dnft.service.AtomsPaymentServices;
import com.secura.dnft.service.DeepLinkServices;
import com.secura.dnft.service.FlatServices;
import com.secura.dnft.service.GenericService;
import com.secura.dnft.service.PaymentServices;
import com.secura.dnft.service.ProfileServices;
import com.secura.dnft.service.RazorPayPaymentServices;
import com.secura.dnft.service.ReceiptServices;
import com.secura.dnft.service.TransactionAndReportsService;
import com.secura.dnft.service.WorklistService;

import jakarta.servlet.http.HttpServletRequest;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/publicapis")
public class PublicApisController {

	private static final String PUBLIC_USER_ID = "ext";
	private static final String PUBLIC_APARTMENT_ID = "APRT001";

	@Autowired
	private FlatServices flatServices;

	@Autowired
	private FlatRepository flatRepository;

	@Autowired
	private DueAmountDetailsRepository dueAmountDetailsRepository;

	@Autowired
	private PaymentServices paymentServices;

	@Autowired
	private RazorPayPaymentServices razorPayPaymentServices;
	
	@Autowired
	private AtomsPaymentServices atomsPaymentServices;

	@Autowired
	private DeepLinkServices deepLinkServices;

	@Autowired
	private ProfileServices profileServices;
	
	@Autowired
	private GenericService genericService;
	
	@Autowired
	TransactionAndReportsService transactionAndReportsService;
	
	@Autowired
	private WorklistService worklistService;

	@Autowired
	private CreditNoteInterface creditNoteInterface;
	
	@Autowired
	ReceiptServices receiptServices;
	

	@PostMapping("/getFlatsPublic")
	@CrossOrigin(origins = "*")
	public GetAllFlatsResponse getFlatsPublic(@RequestBody GetAllFlatsRequest request) {
		return flatServices.getAllFlats(request);
	}

	@PostMapping("/getDueDetailsForFlatPublic")
	@CrossOrigin(origins = "*")
	public GetDueAmountForFlatResponse getDueDetailsForFlatPublic(@RequestBody GetDueAmountForFlatRequest request) {
		try {
			return flatServices.getDueAmountForFlat(request);
		} catch (Exception e) {
			GetDueAmountForFlatResponse response = new GetDueAmountForFlatResponse();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}
	
	@PostMapping("/getDueDetailsAsTransactionDate")
	@CrossOrigin(origins = "*")
	public GetDueAmountForFlatResponse getDueDetailsAsTransactionDate(@RequestBody GetDueAmountForFlatRequest request) {
		try {
			return flatServices.getDueDetailsAsTransactionDate(request);
		} catch (Exception e) {
			GetDueAmountForFlatResponse response = new GetDueAmountForFlatResponse();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}

	@PostMapping("/payduesPublic")
	@CrossOrigin(origins = "*")
	public PayDueResponse payDuesPublic(@RequestBody PayDueRequest request) {
		PayDueResponse response = new PayDueResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);
		if (!isPayDuesPublicRequestValid(request)) {
			response.setMessage(ErrorMessage.ERR_MESSAGE_60);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_60);
			return response;
		}
		try {
			return paymentServices.payDues(request);
		} 
		catch (BusinessException be) {
			response.setMessage(be.getErrorMessage());
			response.setMessageCode(be.getErrorMessageCode());
		}
		catch (Exception e) {
			e.printStackTrace();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}

	@PostMapping("/getOwnerPublic")
	@CrossOrigin(origins = "*")
	public GetOwnerResponse getOwnerPublic(@RequestBody GetOwnerRequest request) {
		GetOwnerResponse response = new GetOwnerResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);
		try {
			GetOwnerResponse getOwnerResponse =profileServices.getOwner(request);
            for(Profile profile: getOwnerResponse.getProfile()) {
            	profile.setPassword(null);
            	profile.setPrflEmailAdrss(genericService.maskEmail(profile.getPrflEmailAdrss()));
            	profile.setPrflPhoneNo(genericService.maskPhoneNumber(profile.getPrflPhoneNo()));
            }
			return getOwnerResponse;
		} catch (Exception e) {
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}

	@PostMapping("/payGatewayCreateOrder")
	@CrossOrigin(origins = "*")
	public PaymentGayewayOrderResponse createOrderPublic(@RequestBody PaymentGayewayOrderRequest request) {
		try {
			return resolvePaymentGatewayService(request != null ? request.getPaymentGateway() : null).createOrder(request);
		} catch (Exception e) {
			e.printStackTrace();
			PaymentGayewayOrderResponse response = new PaymentGayewayOrderResponse();
			response.setGenericHeader(request != null ? request.getGenericHeader() : null);
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}

	@PostMapping("/verifyPaymentPublic")
	@CrossOrigin(origins = "*")
	public PaymentGayewayOrderVerificationResponse verifyPaymentPublic(@RequestBody PaymentGayewayOrderVerificationRequest request) {
		try {
			return resolvePaymentGatewayService(request != null ? request.getPaymentGateway() : null).verifypayment(request);
		} catch (Exception e) {
			PaymentGayewayOrderVerificationResponse response = new PaymentGayewayOrderVerificationResponse();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}
	
	@PostMapping("/getPaymentDetailsPublic")
	@CrossOrigin(origins = "*")
	public PaymentGayewayPaymentDetailResponse getPaymentDetailsPublic(@RequestBody PaymentGayewayPaymentDetailRequest request) {
		try {
			return resolvePaymentGatewayService(request != null ? request.getPaymentGateway() : null).getPaymentDetails(request);
		} catch (Exception e) {
			return new PaymentGayewayPaymentDetailResponse();
		}
	}
	
	@PostMapping("/payOrderPublic")
	@CrossOrigin(origins = "*")
	public PaymentGayewayPayOrderResponse payOrderPublic(@RequestBody PaymentGayewayPayOrderRequest request) {
		try {
			return resolvePaymentGatewayService(request != null ? request.getPaymentGateway() : null).payorder(request);
		} catch (Exception e) {
			PaymentGayewayPayOrderResponse response = new PaymentGayewayPayOrderResponse();
			response.setGenericHeader(request != null ? request.getGenericHeader() : null);
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}
	
	@PostMapping("/processRefundPublic")
	@CrossOrigin(origins = "*")
	public PaymentGayewayProcessRefundResponse processRefundPublic(@RequestBody PaymentGayewayProcessRefundRequest request) {
		try {
			return resolvePaymentGatewayService(request != null ? request.getPaymentGateway() : null).processRefund(request);
		} catch (Exception e) {
			PaymentGayewayProcessRefundResponse response = new PaymentGayewayProcessRefundResponse();
			response.setGenericHeader(request != null ? request.getGenericHeader() : null);
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return response;
		}
	}

	@PostMapping("/validatePriorDuePaymnentPublic")
	@CrossOrigin(origins = "*")
	public GenericResponse validatePriorDuePaymnentPublic(@RequestBody ValidatePriorDuePaymnentRequest request) {
		GenericResponse response = new GenericResponse();
		try {
			return paymentServices.validatePriorDuePaymnent(request);
		}
		catch (Exception e) {
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}
	
	private ThirdPartyPaymentGayeway resolvePaymentGatewayService(String paymentGateway) {
		if ("RAZORPAY".equalsIgnoreCase(paymentGateway)) {
			return razorPayPaymentServices;
		}
		if ("ATOMS".equalsIgnoreCase(paymentGateway)) {
			return atomsPaymentServices;
		}
		if ("DEEPLINK".equalsIgnoreCase(paymentGateway)) {
			return deepLinkServices;
		}
		throw new IllegalArgumentException("Unsupported payment gateway");
	}

	private boolean isPayDuesPublicRequestValid(PayDueRequest request) {
		if (request == null) {
			return false;
		}
		if(request.getFiles().isEmpty()) {
			if(!request.getPaymentTenderDataList().get(0).getTenderName().equalsIgnoreCase(SecuraConstants.TENDER_ONLINE)) {
				return false;
			}
			
		}
		if (!trimValue(request.getDueId()).equals(trimValue(request.getPaidDueDetails().getDueId()))) {
			return false;
		}
		GenericHeader genericHeader = request.getGenericHeader();
		if (genericHeader == null) {
			return false;
		}
		if (!PUBLIC_USER_ID.equalsIgnoreCase(trimValue(genericHeader.getUserId()))) {
			return false;
		}
		if (!PUBLIC_APARTMENT_ID.equalsIgnoreCase(trimValue(genericHeader.getApartmentId()))) {
			return false;
		}
		String flatNo = trimValue(genericHeader.getFlatNo());
		if (!StringUtils.hasText(flatNo)) {
			return false;
		}
		if (flatRepository.findByAprmntIdAndFlatNo(PUBLIC_APARTMENT_ID, flatNo).isEmpty()) {
			return false;
		}
		if (!StringUtils.hasText(trimValue(request.getPaymentId())) || !StringUtils.hasText(trimValue(request.getDueId()))) {
			return false;
		}
		DueAmountDetailsEntity paidDueDetails = request.getPaidDueDetails();
		if (paidDueDetails == null) {
			return false;
		}
		List<DueAmountDetailsEntity> dueDetails = dueAmountDetailsRepository
				.findByPaymentIdAndDueId(trimValue(request.getPaymentId()), trimValue(request.getDueId()));
		if (dueDetails == null || dueDetails.isEmpty()) {
			return false;
		}
		String normalizedFlatNo = normalizeFlatNo(flatNo);
		for (DueAmountDetailsEntity dueDetail : dueDetails) {
			if (dueDetail != null && isFlatApplicableForDue(dueDetail.getApplicableFlats(), normalizedFlatNo)) {
				return true;
			}
		}
		return false;
	}

	private boolean isFlatApplicableForDue(String applicableFlats, String flatNo) {
		if (!StringUtils.hasText(applicableFlats) || !StringUtils.hasText(flatNo)) {
			return false;
		}
		String normalizedApplicableFlats = applicableFlats.trim();
		if ("ALL".equalsIgnoreCase(normalizedApplicableFlats)) {
			return true;
		}
		try {
			List<String> flats = genericService.fromJson(normalizedApplicableFlats, new TypeReference<List<String>>() {});
			if (flats == null) {
				return false;
			}
			for (String applicableFlat : flats) {
				if (flatNo.equals(normalizeFlatNo(applicableFlat))) {
					return true;
				}
			}
			return false;
		} catch (RuntimeException exception) {
			for (String applicableFlat : normalizedApplicableFlats.split(",")) {
				if (flatNo.equals(normalizeFlatNo(applicableFlat))) {
					return true;
				}
			}
			return false;
		}
	}

	private String normalizeFlatNo(String flatNo) {
		String value = trimValue(flatNo);
		return StringUtils.hasText(value) ? value.toUpperCase() : null;
	}

	private String trimValue(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
	
	@PostMapping("/createOTP")
	@CrossOrigin(origins = "*")
	public CreateOtpResponsePublicAPI createOTP(@RequestBody CreateOtpRequest request, HttpServletRequest httpRequest) {
		CreateOtpResponsePublicAPI publicResponse = new CreateOtpResponsePublicAPI();
			Optional<Flat> flatDetails=flatRepository.findByAprmntIdAndFlatNo( request.getGenericHeader().getApartmentId().trim(),  request.getGenericHeader().getFlatNo().trim());
		try {
			if(flatDetails.isPresent()) {
				List<String> ownerProfiles=genericService.fromJson(flatDetails.get().getFlatOwnerList(), new TypeReference<List<String>>() {
      			});
				
			String sessionId = httpRequest.getSession(true).getId();
			CreateOtpResponse otpResponse = genericService.createOTP(sessionId, ownerProfiles, false, true);
			publicResponse.setOtpId(otpResponse.getOtpId());
			List<String> maskedEmails = new ArrayList<>();
			if (otpResponse.getMailIds() != null) {
				maskedEmails.addAll(otpResponse.getMailIds());
			}
			publicResponse.setEmails(maskedEmails);
			publicResponse.setMessage(SuccessMessage.SUCC_MESSAGE_61);
			publicResponse.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_61);
			}
			else {
				throw new BusinessException("NO FLAT", "NO FLAT");
			}
		} catch (BusinessException e) {
			publicResponse.setMessage(e.getErrorMessage());
			publicResponse.setMessageCode(e.getErrorMessageCode());
		} catch (Exception e) {
			e.printStackTrace();
			publicResponse.setMessage(ErrorMessage.ERR_MESSAGE_33);
			publicResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return publicResponse;
	}

	@PostMapping("/validateOTP")
	@CrossOrigin(origins = "*")
	public ValidateOtpResponse validateOTP(@RequestBody ValidateOtpRequest request, HttpServletRequest httpRequest) {
		ValidateOtpResponse response = new ValidateOtpResponse();
		if (request == null || !StringUtils.hasText(request.getOtp()) || !StringUtils.hasText(request.getOtpId())) {
			response.setMessage(ErrorMessage.ERR_MESSAGE_60);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_60);
			return response;
		}
		try {
			String sessionId = httpRequest.getSession(true).getId();
			genericService.validateOTP(sessionId, request.getOtpId().trim(), request.getOtp().trim());
			response.setMessage(SuccessMessage.SUCC_MESSAGE_62);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_62);
		} catch (BusinessException e) {
			response.setMessage(e.getErrorMessage());
			response.setMessageCode(e.getErrorMessageCode());
		} catch (Exception e) {
			e.printStackTrace();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}

	@PostMapping("/creditNoteAvailablePublic")
	@CrossOrigin(origins = "*")
	public CreditNoteAvailableResponse creditNoteAvailablePublic(@RequestBody CreditNoteAvailableRequest request) {
		CreditNoteAvailableResponse response = new CreditNoteAvailableResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);
		try {
			return creditNoteInterface.creditNoteAvailable(request);
		} catch (Exception e) {
			e.printStackTrace();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}

	
	@PostMapping("/viewCreditNoteDetailsPublic")
	@CrossOrigin(origins = "*")
	public ViewCreditNoteDetailsResponse creditNoteAvailablePublic(@RequestBody ViewCreditNoteDetailsRequest request) {
		ViewCreditNoteDetailsResponse response = new ViewCreditNoteDetailsResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);
		try {
			return creditNoteInterface.viewCreditNoteDetails(request);
		} catch (Exception e) {
			e.printStackTrace();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}
	
	
	@PostMapping("/rejectTransactionWorkList")
	@CrossOrigin(origins = "*")
	public GenericResponse rejectTransctionWorkList(@RequestBody RejectTransactionWorkListRequest request) {
		GenericResponse response = new GenericResponse();
		try {
			GetTransactionRequest getTransactionRequest = new GetTransactionRequest();
			getTransactionRequest.setGenericHeader(request.getGenericHeader());
			getTransactionRequest.setTransactionId(request.getTransactionId());
			GetTransactionResponse getTransactionResponse=transactionAndReportsService.getTransaction(getTransactionRequest);
			Optional<TransactionResponseItem> transactionResponseItem=getTransactionResponse.getTransactionList().stream().filter(trn->trn.getTrnscId().equals(request.getTransactionId())).findFirst();
			if(transactionResponseItem.isPresent()) {
				if(null!=transactionResponseItem.get().getWorkListId() && !transactionResponseItem.get().getWorkListId().isEmpty()) {
					 ActionTransactionReviewWorkListRequest actionWorkListrequest= new ActionTransactionReviewWorkListRequest();
					 actionWorkListrequest.setGenericHeader(request.getGenericHeader());
					 actionWorkListrequest.setWorklistId(transactionResponseItem.get().getWorkListId());
					 actionWorkListrequest.setAction(SecuraConstants.ACTION_REJECT);
					 return worklistService.actionTransactionReviewWorkList(actionWorkListrequest);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}
	
	
	  @PostMapping(value = "/atom/return")	 
	  @CrossOrigin(origins = "*")
	    public ResponseEntity<Void> atomReturn(   @RequestParam MultiValueMap<String, String> formData) {
		 try {
			 ObjectMapper objectMapper = new ObjectMapper();
              System.out.println("========== ATOM RETURN API HIT ==========");
			 String merchId = formData.getFirst("merchId");
			    String encData = formData.getFirst("encData");
			    System.out.println(merchId + " "+ encData);
			    String decryptedData = atomsPaymentServices.extractReturnURLlData(encData, merchId);
			    System.out.println("Decrypted Data: " +decryptedData);
			 

			    AtomTransactionResponse response =
			            objectMapper.readValue(decryptedData,
			                    AtomTransactionResponse.class);
			    
			    PayDueRequest payDueRequest= createPaymentDueRequest(response);
                paymentServices.payDues(payDueRequest);
			    
//			 URI redirectUri = URI.create(
//				        "https://dnfaoa.org/payment-confirmation?ref=" + "SKIMBNB"
//				    );
			   
			    
//			 URI redirectUri = URI.create(
//				        "https://dnfaoa.org/"
//				    );
			    URI redirectUri = URI.create(
				        "http://localhost:5000/paymentconfirmation?data="+payDueRequest.getTransactionId()+"&aprmntId="+payDueRequest.getGenericHeader().getApartmentId()
				    );

                
//			    URI redirectUri = UriComponentsBuilder
//			            .fromUriString("http://localhost:5000/paymentconfirmation")
//			            .queryParam("data", payDueRequest.getTransactionId())
//			            .queryParam(
//			                    "aprmntId",
//			                    payDueRequest.getGenericHeader().getApartmentId())
//			            .build()
//			            .encode()
//			            .toUri();
//			    
//			    String targetUrl = objectMapper.writeValueAsString(redirectUri.toString());
//
//			    String html = """
//			            <!doctype html>
//			            <html>
//			            <head><meta charset="utf-8"><title>Payment Confirmation</title></head>
//			            <body>
//			              <p>Opening payment confirmation...</p>
//			              <a id="confirmation-link" target="_blank" rel="noopener noreferrer">
//			                Open payment confirmation
//			              </a>
//			              <script>
//			                const target = %s;
//			                document.getElementById('confirmation-link').href = target;
//			                const opened = window.open(target, '_blank');
//			                if (!opened) {
//			                  document.body.insertAdjacentHTML(
//			                    'afterbegin',
//			                    '<p>Your browser blocked the new tab. Use the link below.</p>'
//			                  );
//			                }
//			              </script>
//			            </body>
//			            </html>
//			            """.formatted(targetUrl);
			    
//             return ResponseEntity.ok()
//                    .contentType(MediaType.TEXT_HTML)
//                                .body(html);
			 return ResponseEntity
			            .status(HttpStatus.SEE_OTHER) // HTTP 303
			            .location(redirectUri)
			            .build();
			 
			 
		 } catch (Exception e) {
			 return ResponseEntity
		                .status(HttpStatus.INTERNAL_SERVER_ERROR)
		                .build();
		 }
	            }
	  
	  
	  public PayDueRequest createPaymentDueRequest(AtomTransactionResponse response) {
		  PayDueRequest payDueRequest= new PayDueRequest();
		   
		   String merchnatTransationId= response.getPayInstrument().getMerchDetails().getMerchTxnId();
		    String[] parts = merchnatTransationId.split("-");
		    
		    String apartmentId=parts[1];
		    String flatId=parts[2];
		    String userId=parts[3];
		    String securaTransactionId=parts[4];
		    String paymentId=parts[5];
		    GenericHeader genericHeader = new GenericHeader();
		    genericHeader.setApartmentId(apartmentId);
		    genericHeader.setFlatNo(flatId);
		    genericHeader.setUserId(userId);
		    
		    PayDetails payDetais =response.getPayInstrument().getPayDetails();
		    payDueRequest.setTransactionId(securaTransactionId);
		    payDueRequest.setAmount(payDetais.getTotalAmount().toString());
		    payDueRequest.setTransactionStatus(response.getPayInstrument().getResponseDetails().getMessage());
		    payDueRequest.setPaymentId(paymentId);
		    payDueRequest.setGenericHeader(genericHeader);
		    List<PaymentTenderData> paymentTenderDataList = new ArrayList<>();
		    PaymentTenderData paymentTenderData= new PaymentTenderData();
		    paymentTenderData.setAmountPaid(response.getPayInstrument().getPayDetails().getAmount().toString());
		    paymentTenderData.setTenderName(SecuraConstants.TENDER_ONLINE);
		    paymentTenderDataList.add(paymentTenderData);
		    payDueRequest.setPaymentTenderDataList(paymentTenderDataList);
		    payDueRequest.setThirdPartyTransactionId(response.getPayInstrument().getPayDetails().getAtomTxnId().toString());
		  return payDueRequest;
		  
	  }
	  
	  
	  @GetMapping("/transactionConfirmation")
	  public GetTransactionResponse transactionConfirmation(
	          @RequestParam("trnId") String trnId,
	          @RequestParam("aprmntId") String aprmntId) {

		  GetTransactionRequest getTransactionRequest = new GetTransactionRequest();
		  GenericHeader genericHeader = new GenericHeader();
		  genericHeader.setApartmentId(aprmntId);
		  getTransactionRequest.setGenericHeader(genericHeader);
		  getTransactionRequest.setTransactionId(trnId);
	      // Add your transaction confirmation logic here
		  GetTransactionResponse getTransactionResponse=transactionAndReportsService.getTransaction(getTransactionRequest);
		  GenerateReceiptRequest generateReceiptRequest = new GenerateReceiptRequest();
		  generateReceiptRequest.setGenericHeader(genericHeader);
		  generateReceiptRequest.setReceiptNumber(getTransactionResponse.getTransactionList().get(0).getReceiptNumber());
		  try {
			  CreateReceiptResponse createReceiptResponse=receiptServices.generateReceipt(generateReceiptRequest);
			  
			  if(null!=createReceiptResponse) {
				  getTransactionResponse.setReceipt(createReceiptResponse.getReceipt());
			  }
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		  return getTransactionResponse;
		  
	  }
	  

	  
}
