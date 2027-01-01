package com.secura.dnft.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.secura.dnft.bean.BankAccountDetails;
import com.secura.dnft.bean.ExternalTransactionDetails;
import com.secura.dnft.dao.DueAmountDetailsRepository;
import com.secura.dnft.dao.FlatRepository;
import com.secura.dnft.dao.OwnerRepository;
import com.secura.dnft.dao.PaymentRepository;
import com.secura.dnft.dao.ProfileRepository;
import com.secura.dnft.dao.TransDueDetailsRepository;
import com.secura.dnft.dao.TransactionRepository;
import com.secura.dnft.entity.DueAmountDetailsEntity;
import com.secura.dnft.entity.Flat;
import com.secura.dnft.entity.Owner;
import com.secura.dnft.entity.PaymentEntity;
import com.secura.dnft.entity.Profile;
import com.secura.dnft.entity.TransDueDetailsEntity;
import com.secura.dnft.entity.TransDueDetailsEntityId;
import com.secura.dnft.entity.Transaction;
import com.secura.dnft.generic.bean.ErrorMessage;
import com.secura.dnft.generic.bean.ErrorMessageCode;
import com.secura.dnft.generic.bean.Name;
import com.secura.dnft.generic.bean.SecuraConstants;
import com.secura.dnft.generic.bean.SuccessMessage;
import com.secura.dnft.generic.bean.SuccessMessageCode;
import com.secura.dnft.request.response.BankInstrumentTenderDetails;
import com.secura.dnft.request.response.CompletedPaymentDetails;
import com.secura.dnft.request.response.DefaultPayment;
import com.secura.dnft.request.response.Defaulter;
import com.secura.dnft.request.response.ExternalTransactionNoDetails;
import com.secura.dnft.request.response.GenericHeader;
import com.secura.dnft.request.response.GetBalanceSheetRequest;
import com.secura.dnft.request.response.GetBalanceSheetResponse;
import com.secura.dnft.request.response.GetBankDetailsRequest;
import com.secura.dnft.request.response.GetBankDetailsResponse;
import com.secura.dnft.request.response.GetDefaulterRequest;
import com.secura.dnft.request.response.GetDefaulterResponse;
import com.secura.dnft.request.response.GetDueAmountForFlatRequest;
import com.secura.dnft.request.response.GetDueAmountForFlatResponse;
import com.secura.dnft.request.response.GetOwnerRequest;
import com.secura.dnft.request.response.GetOwnerResponse;
import com.secura.dnft.request.response.GetPaymentDetailsRequest;
import com.secura.dnft.request.response.GetPaymentDetailsResponse;
import com.secura.dnft.request.response.GetPaymentUtilDetailsRequest;
import com.secura.dnft.request.response.GetPaymentUtilDetailsResponse;
import com.secura.dnft.request.response.GetTransactionByPageRequest;
import com.secura.dnft.request.response.GetTransactionRequest;
import com.secura.dnft.request.response.GetTransactionResponse;
import com.secura.dnft.request.response.PaymentTenderData;
import com.secura.dnft.request.response.ReportPaymentData;
import com.secura.dnft.request.response.TransactionResponseItem;
import com.secura.dnft.request.response.UpdateTransactionRefRequest;
import com.secura.dnft.request.response.UpdateTransactionRefResponse;
import com.secura.dnft.security.BusinessException;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

@Service
public class TransactionAndReportsService {

	private static final Logger LOGGER = LoggerFactory.getLogger(TransactionAndReportsService.class);

	private static final String TRNS_TYPE_DEBIT = "DEBIT";
	private static final String TRNS_TYPE_CREDIT = "CREDIT";
	private static final String TRNS_STATUS_SUCCESS = "SUCCESS";
	private static final String OTHERS_KEY = "Others";
	private static final String PAYMENT_TYPE_MANDATORY = "MANDATORY";

	@Autowired
	TransactionRepository transactionRepository;

	@Autowired
	PaymentRepository paymentRepository;

	@Autowired
	GenericService genericService;

	@Autowired
	DueAmountDetailsRepository dueAmountDetailsRepository;

	@Autowired
	FlatRepository flatRepository;

	@Autowired
	OwnerRepository ownerRepository;

	@Autowired
	ProfileRepository profileRepository;

	@Autowired
	PaymentUtilService paymentUtilService;

	@Autowired
	GoogleDriveService googleDriveService;

	@Autowired
	private ProfileServices profileServices;

	@Autowired
	ApartmentService apartmentService;

	@Autowired
	TransDueDetailsRepository transDueDetailsRepository;

	@Value("${transaction.chunk}")
	private Integer transactionChunkSize;

	@Autowired
	FlatServices flatServices;

	// Kept below the default DB connection pool size so other requests are not starved
	private final ExecutorService defaulterExecutor = Executors.newFixedThreadPool(5);

	Logger logger = LoggerFactory.getLogger(this.getClass());

	public GetTransactionResponse getTransaction(GetTransactionRequest request) {
		GetTransactionResponse response = new GetTransactionResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);

		List<Transaction> transactions = new ArrayList<>();
		String transactionId = request != null ? request.getTransactionId() : null;
		String aprmntId = request != null && request.getGenericHeader() != null
				? request.getGenericHeader().getApartmentId()
				: null;

		if (transactionId != null && !transactionId.isBlank()) {
			transactions = transactionRepository.findByAprmntIdAndTrnscId(aprmntId, transactionId);
		} else if (aprmntId != null && !aprmntId.isBlank()) {
			transactions = transactionRepository.findByAprmntId(aprmntId);
		}

		// List<TransactionResponseItem> transactionList = new ArrayList<>();
		List<TransactionResponseItem> transactionList = transactions.stream()
				.map(trns -> toResponseItem(trns, request.getGenericHeader())).collect(Collectors.toList());

//		for (Transaction transaction : transactions) {
//			transactionList.add(toResponseItem(transaction));
//		}
       if(request.getTransactionId() !=null && transactionList.size()==1) {
    	   String externalTransactionNo=transactionList.get(0).getExternalTransactionReferenceNumber();
    	   TransactionResponseItem requiredTransationDetails=transactionList.get(0);
    	   if(null!=externalTransactionNo && !externalTransactionNo.isBlank()) {
    		   List<Transaction> duplicate=transactionRepository.findByAprmntIdAndThirdPartyTrnsRefAndTrnsStatus(request.getGenericHeader().getApartmentId(),externalTransactionNo,SecuraConstants.TRANSACTION_STATUS_SUCCESS);
    		  
    		   if(requiredTransationDetails.getTrnsStatus().equals(SecuraConstants.TRANSACTION_STATUS_PENDING) &&  !duplicate.isEmpty()) {
    		   ExternalTransactionNoDetails externalTransactionNoDetails= new ExternalTransactionNoDetails();
    		   externalTransactionNoDetails.setExternalTransactionReferenceNumber(externalTransactionNo);
    		   externalTransactionNoDetails.setTrnsactions(duplicate);
    		   externalTransactionNoDetails.setUsedInMultipleTransction(true);
    		   response.setExternalTransactionNoDetails(externalTransactionNoDetails);
    		  }
    		   if(requiredTransationDetails.getTrnsStatus().equals(SecuraConstants.TRANSACTION_STATUS_SUCCESS) && duplicate.size()>1 ) {
    			   ExternalTransactionNoDetails externalTransactionNoDetails= new ExternalTransactionNoDetails();
        		   externalTransactionNoDetails.setExternalTransactionReferenceNumber(externalTransactionNo);
        		   externalTransactionNoDetails.setTrnsactions(duplicate);
        		   externalTransactionNoDetails.setUsedInMultipleTransction(true);
        		   response.setExternalTransactionNoDetails(externalTransactionNoDetails);
    		   }
    	   }
    	   
           }
		response.setTransactionList(transactionList);
		if (transactionList.isEmpty()) {
			response.setMessage(SuccessMessage.SUCC_MESSAGE_42);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_42);
		} else {
			response.setMessage(SuccessMessage.SUCC_MESSAGE_41);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_41);
		}
		return response;
	}

	public GetBalanceSheetResponse getBalanceSheet(GetBalanceSheetRequest request) {
		GetBalanceSheetResponse response = new GetBalanceSheetResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);

		LocalDate toDate = (request != null && request.getToDate() != null) ? request.getToDate() : LocalDate.now();
		LocalDate fromDate = (request != null && request.getFromDate() != null) ? request.getFromDate()
				: toDate.minusYears(1);
		response.setFromDate(fromDate);
		response.setToDate(toDate);

		String aprmntId = request != null && request.getGenericHeader() != null
				? request.getGenericHeader().getApartmentId()
				: null;

		LocalDateTime fromDateTime = fromDate.atStartOfDay();
		LocalDateTime toDateTime = toDate.atTime(LocalTime.MAX);

		response.setDebitPaymentData(buildDebitPaymentData(aprmntId, fromDateTime, toDateTime));
		response.setCreditPaymentData(buildCreditPaymentData(aprmntId, fromDateTime, toDateTime));

		response.setMessage(SuccessMessage.SUCC_MESSAGE_41);
		response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_41);
		return response;
	}

	public GetDefaulterResponse getDefaulterList(GetDefaulterRequest request) {
		GetDefaulterResponse response = initializeDefaulterResponse(request);
		String apartmentId = request != null && request.getGenericHeader() != null
				? request.getGenericHeader().getApartmentId()
				: null;
		if (!hasText(apartmentId)) {
			response.setMessage(ErrorMessage.ERR_MESSAGE_05);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_05);
			return response;
		}

		List<String> requestedPaymentIds = normalizeRequestPaymentIds(request != null ? request.getPaymentId() : null);
		if (requestedPaymentIds.isEmpty()) {
			markDefaulterResponseSuccess(response);
			return response;
		}

		Map<String, DefaulterAccumulator> defaulterMap = new LinkedHashMap<>();
		Map<String, BigDecimal> amountPaidCache = new HashMap<>();
		Map<String, Optional<Flat>> flatCache = new HashMap<>();
		Map<String, String> flatAreaCache = new HashMap<>();
		Map<String, List<Owner>> ownerCache = new HashMap<>();
		Map<String, Optional<Profile>> profileCache = new HashMap<>();
		Map<String, BigDecimal> totalDueCache = new HashMap<>();

		for (String paymentId : requestedPaymentIds) {
			List<PaymentEntity> paymentEntities = paymentRepository.findByPaymentIdAndAprmtId(paymentId, apartmentId);
			if (paymentEntities == null || paymentEntities.isEmpty() || !isActiveMandatoryPayment(paymentEntities)) {
				continue;
			}

			String paymentCapita = resolvePaymentCapita(paymentEntities);
			List<DueAmountDetailsEntity> overdueDues = dueAmountDetailsRepository.findByPaymentId(paymentId).stream()
					.filter(Objects::nonNull).filter(this::isOverdueDue).collect(Collectors.toList());
			if (isPerSqftCapita(paymentCapita)) {
				processPerSqftDues(apartmentId, paymentId, paymentEntities, paymentCapita, overdueDues, defaulterMap,
						flatCache, flatAreaCache);
			} else {
				processSelectedCycleDues(paymentId, paymentEntities, paymentCapita, overdueDues, overdueDues,
						defaulterMap);
			}
		}

		List<Defaulter> defaulterList = new ArrayList<>();
		for (DefaulterAccumulator accumulator : defaulterMap.values()) {
			List<DefaultPayment> defaultPayments = new ArrayList<>();
			for (DefaultPaymentAccumulator paymentAccumulator : accumulator.defaultPaymentMap().values()) {
				BigDecimal totalDue = resolveTotalDue(apartmentId, paymentAccumulator.paymentId(), accumulator.flatId(),
						paymentAccumulator.totalDue(), totalDueCache);
				BigDecimal amountPaid = resolveAmountPaid(paymentAccumulator.paymentId(), accumulator.flatId(),
						amountPaidCache);
				BigDecimal amountToBePaid = totalDue.subtract(amountPaid);
				if (amountToBePaid.compareTo(BigDecimal.ZERO) <= 0) {
					continue;
				}
				DefaultPayment defaultPayment = new DefaultPayment();
				defaultPayment.setPaymentId(paymentAccumulator.paymentId());
				defaultPayment.setPaymentName(paymentAccumulator.paymentName());
				defaultPayment.setPaymentCapita(formatDisplayValue(paymentAccumulator.paymentCapita()));
				defaultPayment.setTotalDue(formatAmount(totalDue));
				defaultPayment.setAmountPaid(formatAmount(amountPaid));
				defaultPayment.setAmountTobePaid(formatAmount(amountToBePaid));
				defaultPayment.setPenalty(formatAmount(paymentAccumulator.penalty()));
				defaultPayment.setLastDueDate(paymentAccumulator.lastDueDate());
				defaultPayments.add(defaultPayment);
			}
			if (defaultPayments.isEmpty()) {
				continue;
			}

			List<Profile> ownerProfiles = resolveOwnerProfiles(apartmentId, accumulator.flatId(), flatCache, ownerCache,
					profileCache);
			Defaulter defaulter = new Defaulter();
			defaulter.setFlatId(accumulator.flatId());
			defaulter.setBuiltUpArea(resolveFlatAreaTypeDisplay(apartmentId, accumulator.flatId(), flatCache));
			defaulter.setOwnerNames(resolveOwnerNames(ownerProfiles));
			defaulter.setPhoneNumber(resolvePhoneNumber(ownerProfiles));
			defaulter.setEmailId(resolveEmailId(ownerProfiles));
			defaulter.setDefaultPaymentList(defaultPayments);
			defaulterList.add(defaulter);
		}
		response.setDefaulterList(defaulterList);
		response.setTotalDefaulters(defaulterList.size());
		updateDefaulterTotals(response, apartmentId, requestedPaymentIds);
		markDefaulterResponseSuccess(response);
		return response;
	}

	public GetDefaulterResponse getDefaulterForPaymentId(GetDefaulterRequest request) {
		GetDefaulterResponse response = initializeDefaulterResponse(request);
		response.setGenericHeader(null);
		GenericHeader header = request != null ? request.getGenericHeader() : null;
		String apartmentId = header != null ? header.getApartmentId() : null;
		if (!hasText(apartmentId)) {
			LOGGER.warn("getDefaulterForPaymentId: apartmentId is missing");
			return markDefaulterResponseError(response, ErrorMessage.ERR_MESSAGE_05, ErrorMessageCode.ERR_MESSAGE_05);
		}
		List<String> paymentIds = request.getPaymentId();
		if (paymentIds == null || paymentIds.size() != 1 || !hasText(paymentIds.get(0))) {
			LOGGER.warn("getDefaulterForPaymentId: exactly one paymentId is required, received={}", paymentIds);
			return markDefaulterResponseError(response, ErrorMessage.ERR_MESSAGE_74, ErrorMessageCode.ERR_MESSAGE_74);
		}
		String paymentId = paymentIds.get(0).trim();

		try {
			List<PaymentEntity> paymentEntities = paymentRepository.findByPaymentIdAndAprmtId(paymentId, apartmentId);
			if (paymentEntities == null || paymentEntities.isEmpty()) {
				LOGGER.error("getDefaulterForPaymentId: payment not found, apartmentId={}, paymentId={}", apartmentId,
						paymentId);
				return markDefaulterResponseError(response, ErrorMessage.ERR_MESSAGE_75,
						ErrorMessageCode.ERR_MESSAGE_75);
			}
			PaymentEntity payment = paymentEntities.get(0);
			List<Flat> flats = flatRepository.findByAprmntId(apartmentId);

			// Keyed the same way as the entries of flat_pndng_paymnt_lst: dueId_cycle_flatArea_dueDate
			Map<String, DueAmountDetailsEntity> overdueDues = dueAmountDetailsRepository.findByPaymentId(paymentId)
					.stream().filter(this::isOverdueDue).filter(due -> apartmentId.equals(due.getAprmntId()))
					.collect(Collectors.toMap(this::buildPendingDueKey, due -> due, (first, second) -> first,
							LinkedHashMap::new));

			List<Transaction> transactions = transactionRepository.findByAprmntIdAndPymntIdAndTrnsStatus(apartmentId,
					paymentId, TRNS_STATUS_SUCCESS);

			Map<String, Flat> flatsById = new LinkedHashMap<>();
			Map<String, List<String>> overdueFlatMap = new LinkedHashMap<>();
			for (Flat flat : flats) {
				List<String> overdueKeys = parseStringList(flat.getFlatPndngPaymntLst()).stream()
						.filter(overdueDues::containsKey).distinct().collect(Collectors.toList());
				if (!overdueKeys.isEmpty()) {
					flatsById.put(flat.getFlatNo(), flat);
					overdueFlatMap.put(flat.getFlatNo(), overdueKeys);
				}
			}

			List<CompletableFuture<Defaulter>> futures = overdueFlatMap.entrySet().stream()
					.map(entry -> CompletableFuture.supplyAsync(() -> createDefaulter(header, flatsById.get(entry.getKey()),
							entry.getValue(), payment, overdueDues, transactions), defaulterExecutor))
					.collect(Collectors.toList());
			// Flats whose dues the calculator drops (e.g. a closed optional payment) have nothing to pay
			List<Defaulter> defaulters = futures.stream().map(CompletableFuture::join).filter(Objects::nonNull)
					.collect(Collectors.toList());

			response.setDefaulterList(defaulters);
			response.setTotalDefaulters(defaulters.size());
			response.setTotalMoneyCollected(formatAmount(sumTransactionAmounts(transactions)));
			response.setTotalExpectedToBeCollect(formatAmount(defaulters.stream()
					.flatMap(defaulter -> defaulter.getDefaultPaymentList().stream())
					.map(defaultPayment -> parseBigDecimal(defaultPayment.getAmountTobePaid()))
					.reduce(BigDecimal.ZERO, BigDecimal::add)));
			markDefaulterResponseSuccess(response);
		} catch (RuntimeException exception) {
			LOGGER.error("getDefaulterForPaymentId failed: apartmentId={}, paymentId={}", apartmentId, paymentId,
					exception);
			return markDefaulterResponseError(response, ErrorMessage.ERR_MESSAGE_76, ErrorMessageCode.ERR_MESSAGE_76);
		}
		return response;
	}

	private Defaulter createDefaulter(GenericHeader header, Flat flat, List<String> overdueKeys, PaymentEntity payment,
			Map<String, DueAmountDetailsEntity> overdueDues, List<Transaction> transactions) {
		String flatId = flat.getFlatNo();
		BigDecimal amountToBePaid = BigDecimal.ZERO;
		BigDecimal penalty = BigDecimal.ZERO;
		LocalDate lastDueDate = null;
		boolean payable = false;
		for (String overdueKey : overdueKeys) {
			DueAmountDetailsEntity overdueDue = overdueDues.get(overdueKey);
			GetDueAmountForFlatRequest dueRequest = new GetDueAmountForFlatRequest();
			dueRequest.setGenericHeader(header);
			dueRequest.setFlatId(flatId);
			dueRequest.setTransactionDate(LocalDate.now());
			dueRequest.setSpecificDue(overdueDue);

			GetDueAmountForFlatResponse dueResponse = flatServices.getDueDetailsAsTransactionDate(dueRequest);
			if (dueResponse == null || dueResponse.getDueDetails() == null) {
				throw new IllegalStateException("Due calculation failed for flatId=" + flatId + ", due=" + overdueKey);
			}
			Optional<DueAmountDetailsEntity> calculatedDue = dueResponse.getDueDetails().values().stream()
					.flatMap(List::stream).findFirst();
			if (calculatedDue.isEmpty()) {
				continue;
			}
			payable = true;
			amountToBePaid = amountToBePaid.add(parseBigDecimal(calculatedDue.get().getTotalAmount()));
			penalty = penalty.add(parseBigDecimal(calculatedDue.get().getFineAmount()));
			if (lastDueDate == null || overdueDue.getDueDate().isAfter(lastDueDate)) {
				lastDueDate = overdueDue.getDueDate();
			}
		}
		if (!payable) {
			return null;
		}

		List<Transaction> flatTransactions = transactions.stream()
				.filter(transaction -> flatId.equalsIgnoreCase(transaction.getFlatId())).collect(Collectors.toList());
		BigDecimal amountPaid = sumTransactionAmounts(flatTransactions);

		DefaultPayment defaultPayment = new DefaultPayment();
		defaultPayment.setPaymentId(payment.getPaymentId());
		defaultPayment.setPaymentName(payment.getPaymentName());
		defaultPayment.setPaymentCapita(formatDisplayValue(payment.getPaymentCapita()));
		defaultPayment.setTotalDue(formatAmount(amountPaid.add(amountToBePaid)));
		defaultPayment.setAmountPaid(formatAmount(amountPaid));
		defaultPayment.setAmountTobePaid(formatAmount(amountToBePaid));
		defaultPayment.setPenalty(formatAmount(penalty));
		defaultPayment.setLastDueDate(lastDueDate);
		defaultPayment.setLastDueDatePaid(flatTransactions.stream().map(Transaction::getDueDetails)
				.map(this::parseDueDate).filter(Objects::nonNull).max(LocalDate::compareTo).orElse(null));

		List<String> ownerIds = parseStringList(flat.getFlatOwnerList());
		List<Profile> profiles = ownerIds.stream().map(profileRepository::findById).flatMap(Optional::stream)
				.collect(Collectors.toList());

		Defaulter defaulter = new Defaulter();
		defaulter.setFlatId(flatId);
		defaulter.setBuiltUpArea(flat.getFlatArea());
		defaulter.setOwnerNames(ownerIds.stream()
				.map(ownerId -> Name.toStringWithProfileID(ownerId, new Name(), profileRepository, genericService))
				.collect(Collectors.toList()));
		defaulter.setPhoneNumber(joinDistinct(profiles, Profile::getPrflPhoneNo));
		defaulter.setEmailId(joinDistinct(profiles, Profile::getPrflEmailAdrss));
		defaulter.setDefaultPaymentList(List.of(defaultPayment));
		return defaulter;
	}

	private String buildPendingDueKey(DueAmountDetailsEntity due) {
		return due.getDueId() + "_" + due.getCollectionCycle() + "_" + due.getFlatArea() + "_" + due.getDueDate();
	}

	private LocalDate parseDueDate(String pendingDueKey) {
		if (!hasText(pendingDueKey)) {
			return null;
		}
		try {
			return LocalDate.parse(pendingDueKey.substring(pendingDueKey.lastIndexOf('_') + 1).trim());
		} catch (DateTimeParseException exception) {
			return null;
		}
	}

	private BigDecimal sumTransactionAmounts(List<Transaction> transactions) {
		return transactions.stream().map(Transaction::getTrnsAmt).map(this::parseBigDecimal).reduce(BigDecimal.ZERO,
				BigDecimal::add);
	}

	private String joinDistinct(List<Profile> profiles, Function<Profile, String> field) {
		String joined = profiles.stream().map(field).filter(this::hasText).map(String::trim).distinct()
				.collect(Collectors.joining(","));
		return joined.isEmpty() ? null : joined;
	}

	private GetDefaulterResponse markDefaulterResponseError(GetDefaulterResponse response, String message,
			String messageCode) {
		response.setMessage(message);
		response.setMessageCode(messageCode);
		return response;
	}

	@PreDestroy
	void shutdownDefaulterExecutor() {
		defaulterExecutor.shutdown();
	}

	private List<ReportPaymentData> buildDebitPaymentData(String aprmntId, LocalDateTime from, LocalDateTime to) {
		List<Transaction> debitTrns = aprmntId != null
				? transactionRepository.findByAprmntIdAndTrnsTypeAndTrnsDateBetween(aprmntId, TRNS_TYPE_DEBIT, from, to)
				: new ArrayList<>();

		Map<String, BigDecimal> causeAmountMap = new LinkedHashMap<>();
		for (Transaction trns : debitTrns) {
			String cause = trns.getCause() != null && !trns.getCause().isBlank() ? trns.getCause() : OTHERS_KEY;
			BigDecimal amt = parseBigDecimal(trns.getTrnsAmt());
			causeAmountMap.merge(cause, amt, BigDecimal::add);
		}

		List<ReportPaymentData> result = new ArrayList<>();
		for (Map.Entry<String, BigDecimal> entry : causeAmountMap.entrySet()) {
			ReportPaymentData data = new ReportPaymentData();
			data.setPaymentName(entry.getKey());
			data.setTotalAmountIncludingTax(entry.getValue().toPlainString());
			result.add(data);
		}
		return result;
	}

	private static final String KEY_PREFIX_PAYMENT = "P:";
	private static final String KEY_PREFIX_CAUSE = "C:";
	private static final String KEY_PREFIX_OTHERS = "O:";

	private List<ReportPaymentData> buildCreditPaymentData(String aprmntId, LocalDateTime from, LocalDateTime to) {
		List<Transaction> creditTrns = aprmntId != null
				? transactionRepository.findByAprmntIdAndTrnsTypeAndTrnsStatusAndTrnsDateBetween(
						aprmntId, TRNS_TYPE_CREDIT, TRNS_STATUS_SUCCESS, from, to)
				: new ArrayList<>();

		// Accumulate per-row sums. Keys are prefixed to distinguish grouping type:
		// "P:<paymentId>" for payment-based, "C:<cause>" for cause-based, "O:Others"
		// for fallback.
		// index: 0=totalAddedCharges, 1=totalAmountExcludingTax,
		// 2=totalAmountIncludingTax, 3=taxCollected
		Map<String, BigDecimal[]> accumulator = new LinkedHashMap<>();

		for (Transaction trns : creditTrns) {
			String effectiveKey;
			if (trns.getPymntId() != null && !trns.getPymntId().isBlank()) {
				effectiveKey = KEY_PREFIX_PAYMENT + trns.getPymntId();
			} else if (trns.getCause() != null && !trns.getCause().isBlank()) {
				effectiveKey = KEY_PREFIX_CAUSE + trns.getCause();
			} else {
				effectiveKey = KEY_PREFIX_OTHERS + OTHERS_KEY;
			}

			BigDecimal trnsAmt = parseBigDecimal(trns.getTrnsAmt());

			// TODO: restore totalAddedCharges and gstAmount from DueAmountDetails on
			// reimplementation
			BigDecimal totalAddedCharges = BigDecimal.ZERO;
			BigDecimal gstAmount = BigDecimal.ZERO;

			BigDecimal totalAmountIncludingTax = trnsAmt;
			BigDecimal totalAmountExcludingTax = trnsAmt.subtract(totalAddedCharges).subtract(gstAmount);
			BigDecimal taxCollected = totalAddedCharges.add(gstAmount);

			BigDecimal[] sums = accumulator.computeIfAbsent(effectiveKey,
					k -> new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO });
			sums[0] = sums[0].add(totalAddedCharges);
			sums[1] = sums[1].add(totalAmountExcludingTax);
			sums[2] = sums[2].add(totalAmountIncludingTax);
			sums[3] = sums[3].add(taxCollected);
		}

		List<ReportPaymentData> result = new ArrayList<>();
		for (Map.Entry<String, BigDecimal[]> entry : accumulator.entrySet()) {
			String effectiveKey = entry.getKey();
			BigDecimal[] sums = entry.getValue();

			ReportPaymentData data = new ReportPaymentData();
			if (effectiveKey.startsWith(KEY_PREFIX_PAYMENT)) {
				String paymentId = effectiveKey.substring(KEY_PREFIX_PAYMENT.length());
				data.setPaymentId(paymentId);
				Optional<PaymentEntity> paymentOpt = paymentRepository.findFirstByPaymentId(paymentId);
				if (paymentOpt.isPresent()) {
					data.setPaymentName(paymentOpt.get().getPaymentName());
					data.setPaymentAmount(paymentOpt.get().getPaymentAmount());
				}
			} else if (effectiveKey.startsWith(KEY_PREFIX_CAUSE)) {
				String cause = effectiveKey.substring(KEY_PREFIX_CAUSE.length());
				data.setPaymentId(cause);
				data.setPaymentName(cause);
			} else {
				data.setPaymentId(OTHERS_KEY);
				data.setPaymentName(OTHERS_KEY);
			}
			data.setTotalAddedCharges(sums[0].toPlainString());
			data.setTotalAmountExcludingTax(roundUp(sums[1]).toPlainString());
			data.setTotalAmountIncludingTax(sums[2].toPlainString());
			data.setTaxCollected(sums[3].toPlainString());
			result.add(data);
		}
		return result;
	}

	private GetDefaulterResponse initializeDefaulterResponse(GetDefaulterRequest request) {
		GetDefaulterResponse response = new GetDefaulterResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);
		response.setDefaulterList(new ArrayList<>());
		response.setTotalDefaulters(0);
		response.setTotalMoneyCollected(BigDecimal.ZERO.toPlainString());
		response.setTotalExpectedToBeCollect(BigDecimal.ZERO.toPlainString());
		return response;
	}

	private void markDefaulterResponseSuccess(GetDefaulterResponse response) {
		response.setMessage(SuccessMessage.SUCC_MESSAGE_45);
		response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_45);
	}

	private void updateDefaulterTotals(GetDefaulterResponse response, String apartmentId,
			List<String> requestedPaymentIds) {
		if (response == null) {
			return;
		}
		BigDecimal totalMoneyCollected = resolveTotalMoneyCollected(apartmentId, requestedPaymentIds);
		BigDecimal totalExpectedToCollect = BigDecimal.ZERO;
		if (response.getDefaulterList() != null) {
			for (Defaulter defaulter : response.getDefaulterList()) {
				if (defaulter == null || defaulter.getDefaultPaymentList() == null) {
					continue;
				}
				for (DefaultPayment defaultPayment : defaulter.getDefaultPaymentList()) {
					if (defaultPayment == null) {
						continue;
					}
					totalExpectedToCollect = totalExpectedToCollect
							.add(parseBigDecimal(defaultPayment.getAmountTobePaid()));
				}
			}
		}
		response.setTotalMoneyCollected(formatAmount(totalMoneyCollected));
		response.setTotalExpectedToBeCollect(formatAmount(totalExpectedToCollect));
	}

	private BigDecimal resolveTotalMoneyCollected(String apartmentId, List<String> requestedPaymentIds) {
		if (!hasText(apartmentId) || requestedPaymentIds == null || requestedPaymentIds.isEmpty()) {
			return BigDecimal.ZERO;
		}
		List<Transaction> transactions = transactionRepository.findByAprmntIdAndPymntIdInAndTrnsStatus(apartmentId,
				requestedPaymentIds, TRNS_STATUS_SUCCESS);
		if (transactions == null || transactions.isEmpty()) {
			return BigDecimal.ZERO;
		}
		return transactions.stream().filter(Objects::nonNull).map(Transaction::getTrnsAmt).map(this::parseBigDecimal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private List<String> normalizeRequestPaymentIds(List<String> paymentIds) {
		if (paymentIds == null || paymentIds.isEmpty()) {
			return Collections.emptyList();
		}
		LinkedHashSet<String> normalized = new LinkedHashSet<>();
		for (String paymentId : paymentIds) {
			if (hasText(paymentId)) {
				normalized.add(paymentId.trim());
			}
		}
		return new ArrayList<>(normalized);
	}

	private boolean isActiveMandatoryPayment(List<PaymentEntity> paymentEntities) {
		boolean active = paymentEntities.stream().filter(Objects::nonNull).map(PaymentEntity::getStatus)
				.filter(this::hasText)
				.anyMatch(status -> SecuraConstants.PAYMENT_STATUS_ACTIVE.equalsIgnoreCase(status.trim()));
		if (!active) {
			return false;
		}
		return paymentEntities.stream().filter(Objects::nonNull).map(PaymentEntity::getPaymentType)
				.filter(this::hasText).anyMatch(type -> PAYMENT_TYPE_MANDATORY.equalsIgnoreCase(type.trim()));
	}

	private boolean isOverdueDue(DueAmountDetailsEntity due) {
		return due != null && due.getDueDate() != null && due.getDueDate().isBefore(LocalDate.now());
	}

	private List<String> findPendingFlatIds(DueAmountDetailsEntity due) {
		List<String> applicableFlats = parseStringList(due != null ? due.getApplicableFlats() : null);
		if (applicableFlats.isEmpty()) {
			return Collections.emptyList();
		}
		List<String> paidFlats = parseStringList(due != null ? due.getPaidFlats() : null);
		return applicableFlats.stream().filter(this::hasText).map(String::trim)
				.filter(flatId -> paidFlats.stream().filter(this::hasText).map(String::trim)
						.noneMatch(paidFlat -> paidFlat.equalsIgnoreCase(flatId)))
				.distinct().collect(Collectors.toList());
	}

	private String resolvePaymentName(List<PaymentEntity> paymentEntities, DueAmountDetailsEntity due) {
		String paymentName = paymentEntities == null ? null
				: paymentEntities.stream().filter(Objects::nonNull).map(PaymentEntity::getPaymentName)
						.filter(this::hasText).findFirst().orElse(null);
		if (hasText(paymentName)) {
			return paymentName;
		}
		return due != null ? due.getPaymentName() : null;
	}

	private String resolvePaymentCapita(List<PaymentEntity> paymentEntities) {
		return paymentEntities == null ? null
				: paymentEntities.stream().filter(Objects::nonNull).map(PaymentEntity::getPaymentCapita)
						.filter(this::hasText).findFirst().orElse(null);
	}

	private void processPerSqftDues(String apartmentId, String paymentId, List<PaymentEntity> paymentEntities,
			String paymentCapita, List<DueAmountDetailsEntity> overdueDues,
			Map<String, DefaulterAccumulator> defaulterMap, Map<String, Optional<Flat>> flatCache,
			Map<String, String> flatAreaCache) {
		List<String> pendingFlatIds = overdueDues.stream().flatMap(due -> findPendingFlatIds(due).stream()).distinct()
				.collect(Collectors.toList());
		for (String flatId : pendingFlatIds) {
			String flatArea = resolveFlatArea(apartmentId, flatId, flatCache, flatAreaCache);
			List<DueAmountDetailsEntity> areaMatchedDues = overdueDues.stream()
					.filter(due -> matchesFlatArea(due, flatArea)).collect(Collectors.toList());
			// areaMatchedDues=areaMatchedDues.stream().filter(amd->
			// amd.getApplicableFlats().contains(flatId)).collect(Collectors.toList());
			// areaMatchedDues=areaMatchedDues.stream().filter(amd->{if(amd.getPaidFlats()!=null
			// && !amd.getPaidFlats().isEmpty() && !amd.getPaidFlats().contains(flatId)) {
			// return true;} else return false;}).collect(Collectors.toList());
			areaMatchedDues = filterPaidFlats(areaMatchedDues, flatId);
			List<DueAmountDetailsEntity> selectedDues = selectHighestPriorityDues(areaMatchedDues);
			List<DueAmountDetailsEntity> selectedDuesForFlat = selectedDues.stream()
					.filter(due -> findPendingFlatIds(due).stream()
							.anyMatch(pendingFlat -> pendingFlat.equalsIgnoreCase(flatId)))
					.collect(Collectors.toList());
			addSelectedDues(paymentId, paymentEntities, paymentCapita, flatId, selectedDuesForFlat,
					resolveLatestDueDate(findPendingDuesForFlat(areaMatchedDues, flatId)), defaulterMap);
		}
	}

	private List<DueAmountDetailsEntity> findPendingDuesForFlat(List<DueAmountDetailsEntity> dues, String flatId) {
		if (!hasText(flatId) || dues == null || dues.isEmpty()) {
			return Collections.emptyList();
		}
		return dues.stream().filter(due -> hasPendingFlatId(due, flatId)).collect(Collectors.toList());
	}

	private boolean hasPendingFlatId(DueAmountDetailsEntity due, String flatId) {
		return findPendingFlatIds(due).stream().anyMatch(pendingFlat -> pendingFlat.equalsIgnoreCase(flatId));
	}

	private LocalDate resolveLatestDueDate(List<DueAmountDetailsEntity> dues) {
		if (dues == null || dues.isEmpty()) {
			return null;
		}
		return dues.stream().map(DueAmountDetailsEntity::getDueDate).filter(Objects::nonNull).max(LocalDate::compareTo)
				.orElse(null);
	}

	private List<DueAmountDetailsEntity> filterPaidFlats(List<DueAmountDetailsEntity> areaMatchedDues, String flatId) {
		List<DueAmountDetailsEntity> newList = new ArrayList<>();
		for (DueAmountDetailsEntity due : areaMatchedDues) {
			if (null != due.getApplicableFlats() && !due.getApplicableFlats().isEmpty()) {
				if (due.getApplicableFlats().contains(flatId)) {
					if (null != due.getPaidFlats() && !due.getPaidFlats().isEmpty()) {
						if (!due.getPaidFlats().contains(flatId)) {
							newList.add(due);
						}
					} else {
						newList.add(due);
					}
				}
			}

		}
		return newList;
	}

	private void processSelectedCycleDues(String paymentId, List<PaymentEntity> paymentEntities, String paymentCapita,
			List<DueAmountDetailsEntity> overdueDues, List<DueAmountDetailsEntity> selectedDues,
			Map<String, DefaulterAccumulator> defaulterMap) {

		List<String> pendingFlatIds = selectedDues.stream().flatMap(due -> findPendingFlatIds(due).stream()).distinct()
				.collect(Collectors.toList());
		for (String flatId : pendingFlatIds) {
			selectedDues = filterPaidFlats(selectedDues, flatId);
			if (!selectedDues.get(0).getCollectionCycle().equals(SecuraConstants.PAYMENT_CYCLE_ONCE)) {
				selectedDues = selectHighestPriorityDues(selectedDues);
			}
			List<DueAmountDetailsEntity> selectedDuesForFlat = findPendingDuesForFlat(selectedDues, flatId);
			addSelectedDues(paymentId, paymentEntities, paymentCapita, flatId, selectedDuesForFlat,
					resolveLatestDueDate(findPendingDuesForFlat(overdueDues, flatId)), defaulterMap);
		}
	}

	private void addSelectedDues(String paymentId, List<PaymentEntity> paymentEntities, String paymentCapita,
			String flatId, List<DueAmountDetailsEntity> dues, LocalDate latestDueDate,
			Map<String, DefaulterAccumulator> defaulterMap) {
		if (dues == null || dues.isEmpty()) {
			return;
		}
		DefaulterAccumulator defaulter = defaulterMap.computeIfAbsent(flatId, DefaulterAccumulator::new);
		DefaultPaymentAccumulator defaultPayment = defaulter.defaultPaymentMap().computeIfAbsent(paymentId,
				ignored -> new DefaultPaymentAccumulator(paymentId, resolvePaymentName(paymentEntities, dues.get(0)),
						paymentCapita));
		dues.forEach(defaultPayment::addDue);
		defaultPayment.trackLastDueDate(latestDueDate);
	}

	private List<DueAmountDetailsEntity> selectHighestPriorityDues(List<DueAmountDetailsEntity> dues) {
		if (dues == null || dues.isEmpty()) {
			return Collections.emptyList();
		}
		int highestPriority = dues.stream().filter(Objects::nonNull).map(DueAmountDetailsEntity::getCollectionCycle)
				.mapToInt(DefaultPaymentAccumulator::resolveCyclePriority).max().orElse(0);
		if (highestPriority <= 0) {
			return Collections.emptyList();
		}
		return dues.stream().filter(Objects::nonNull).filter(
				due -> DefaultPaymentAccumulator.resolveCyclePriority(due.getCollectionCycle()) == highestPriority)
				.collect(Collectors.toList());
	}

	private String resolveFlatArea(String apartmentId, String flatId, Map<String, Optional<Flat>> flatCache,
			Map<String, String> flatAreaCache) {
		if (!hasText(apartmentId) || !hasText(flatId)) {
			return null;
		}
		String cacheKey = buildFlatCacheKey(apartmentId, flatId);
		return flatAreaCache.computeIfAbsent(cacheKey,
				ignored -> flatCache
						.computeIfAbsent(cacheKey, key -> flatRepository.findByAprmntIdAndFlatNo(apartmentId, flatId))
						.map(Flat::getFlatArea).orElse(null));
	}

	private boolean isPerSqftCapita(String paymentCapita) {
		return normalizeCapita(paymentCapita).equals("PERSQFT");
	}

	private String normalizeCapita(String paymentCapita) {
		if (!hasText(paymentCapita)) {
			return "";
		}
		return paymentCapita.trim().toUpperCase(Locale.ENGLISH).replaceAll("[\\s_-]", "");
	}

	private boolean matchesFlatArea(DueAmountDetailsEntity due, String flatArea) {
		if (due == null) {
			return false;
		}
		String dueFlatArea = due.getFlatArea();
		if (!hasText(dueFlatArea) || "ALL".equalsIgnoreCase(dueFlatArea.trim())) {
			return true;
		}
		return hasText(flatArea) && dueFlatArea.trim().equalsIgnoreCase(flatArea.trim());
	}

	private BigDecimal resolveAmountPaid(String paymentId, String flatId, Map<String, BigDecimal> amountPaidCache) {
		String cacheKey = paymentId + "::" + flatId;
		return amountPaidCache.computeIfAbsent(cacheKey, ignored -> {
			List<Transaction> transactions = transactionRepository.findByPymntIdAndFlatIdAndTrnsStatus(paymentId,
					flatId, TRNS_STATUS_SUCCESS);
			if (transactions == null || transactions.isEmpty()) {
				return BigDecimal.ZERO;
			}
			return transactions.stream().filter(Objects::nonNull).map(Transaction::getTrnsAmt)
					.map(this::parseBigDecimal).reduce(BigDecimal.ZERO, BigDecimal::add);
		});
	}

	private BigDecimal resolveTotalDue(String apartmentId, String paymentId, String flatId, BigDecimal fallbackTotalDue,
			Map<String, BigDecimal> totalDueCache) {
		if (!hasText(apartmentId) || !hasText(paymentId) || !hasText(flatId)) {
			return defaultTotalDue(fallbackTotalDue);
		}
		String cacheKey = apartmentId + "::" + paymentId + "::" + flatId;
		return totalDueCache.computeIfAbsent(cacheKey, ignored -> {
			if (paymentUtilService == null) {
				return defaultTotalDue(fallbackTotalDue);
			}
			GetPaymentUtilDetailsRequest request = new GetPaymentUtilDetailsRequest();
			GenericHeader header = new GenericHeader();
			header.setApartmentId(apartmentId);
			request.setGenericHeader(header);
			request.setPaymentId(paymentId);
			request.setFlatId(flatId);
			try {
				GetPaymentUtilDetailsResponse response = paymentUtilService.getPaymentDetails(request);
				if (response != null && hasText(response.getExpectedCollection())) {
					return parseBigDecimal(response.getExpectedCollection());
				}
			} catch (RuntimeException exception) {
				LOGGER.warn(
						"Failed to resolve defaulter total due from PaymentUtilService for apartmentId={}, paymentId={}, flatId={}",
						apartmentId, paymentId, flatId, exception);
				return defaultTotalDue(fallbackTotalDue);
			}
			return defaultTotalDue(fallbackTotalDue);
		});
	}

	private BigDecimal defaultTotalDue(BigDecimal fallbackTotalDue) {
		return fallbackTotalDue != null ? fallbackTotalDue : BigDecimal.ZERO;
	}

	private List<Profile> resolveOwnerProfiles(String apartmentId, String flatId, Map<String, Optional<Flat>> flatCache,
			Map<String, List<Owner>> ownerCache, Map<String, Optional<Profile>> profileCache) {
		LinkedHashSet<String> profileIds = new LinkedHashSet<>();
		List<Owner> owners = ownerCache.computeIfAbsent(flatId, ignored -> {
			List<Owner> records = ownerRepository.findByAprmt_idAndFlatNo(apartmentId, flatId);
			return records == null ? Collections.emptyList() : records;
		});
		for (Owner owner : owners) {
			if (owner == null || !SecuraConstants.PROFILE_STATUS_ACTIVE.equalsIgnoreCase(owner.getStatus())) {
				continue;
			}
			profileIds.addAll(parseStringList(owner.getPrflId()));
		}
		if (profileIds.isEmpty()) {
			String cacheKey = buildFlatCacheKey(apartmentId, flatId);
			Optional<Flat> flat = flatCache.computeIfAbsent(cacheKey,
					ignored -> flatRepository.findByAprmntIdAndFlatNo(apartmentId, flatId));
			flat.map(Flat::getFlatOwnerList).ifPresent(ownerList -> profileIds.addAll(parseStringList(ownerList)));
		}
		List<Profile> profiles = new ArrayList<>();
		for (String profileId : profileIds) {
			Optional<Profile> profile = profileCache.computeIfAbsent(profileId, profileRepository::findById);
			profile.ifPresent(profiles::add);
		}
		return profiles;
	}

	private String resolveFlatAreaTypeDisplay(String apartmentId, String flatId,
			Map<String, Optional<Flat>> flatCache) {
		String cacheKey = buildFlatCacheKey(apartmentId, flatId);
		Optional<Flat> flat = flatCache.computeIfAbsent(cacheKey,
				ignored -> flatRepository.findByAprmntIdAndFlatNo(apartmentId, flatId));
		return formatDisplayValue(flat.map(Flat::getFlatArea).orElse(null));
	}

	private String buildFlatCacheKey(String apartmentId, String flatId) {
		return apartmentId + "::" + flatId;
	}

	private List<String> resolveOwnerNames(List<Profile> profiles) {
		if (profiles == null || profiles.isEmpty()) {
			return new ArrayList<>();
		}
		return profiles.stream().map(this::resolveOwnerName).filter(this::hasText).distinct()
				.collect(Collectors.toList());
	}

	private String resolveOwnerName(Profile profile) {
		if (profile == null) {
			return null;
		}
		if (hasText(profile.getPrflName())) {
			try {
				Name name = genericService.fromJson(profile.getPrflName(), Name.class);
				if (name != null) {
					String resolvedName = buildDisplayName(name);
					if (hasText(resolvedName)) {
						return resolvedName;
					}
				}
			} catch (RuntimeException exception) {
				// ignore and fallback to profile id
			}
		}
		return profile.getPrflId();
	}

	private String buildDisplayName(Name name) {
		List<String> parts = new ArrayList<>();
		if (name == null) {
			return null;
		}
		if (hasText(name.getFirstName())) {
			parts.add(name.getFirstName().trim());
		}
		if (hasText(name.getMiddleName())) {
			parts.add(name.getMiddleName().trim());
		}
		if (hasText(name.getLastName())) {
			parts.add(name.getLastName().trim());
		}
		return parts.isEmpty() ? null : String.join(" ", parts);
	}

	private String resolvePhoneNumber(List<Profile> profiles) {
		if (profiles == null || profiles.isEmpty()) {
			return null;
		}
		List<String> phoneNumbers = profiles.stream().filter(Objects::nonNull).map(Profile::getPrflPhoneNo)
				.filter(this::hasText).map(String::trim).distinct().collect(Collectors.toList());
		return phoneNumbers.isEmpty() ? null : String.join(", ", phoneNumbers);
	}

	private String resolveEmailId(List<Profile> profiles) {
		if (profiles == null || profiles.isEmpty()) {
			return null;
		}
		List<String> emailIds = profiles.stream().filter(Objects::nonNull).map(Profile::getPrflEmailAdrss)
				.filter(this::hasText).map(String::trim).distinct().collect(Collectors.toList());
		return emailIds.isEmpty() ? null : String.join(", ", emailIds);
	}

	private List<String> parseStringList(String json) {
		if (!hasText(json)) {
			return new ArrayList<>();
		}
		try {
			List<String> values = genericService.fromJson(json, new TypeReference<List<String>>() {
			});
			if (values == null) {
				return new ArrayList<>();
			}
			return values.stream().filter(this::hasText).map(String::trim)
					.collect(Collectors.toCollection(ArrayList::new));
		} catch (RuntimeException exception) {
			return new ArrayList<>();
		}
	}

	private String formatAmount(BigDecimal amount) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
			return BigDecimal.ZERO.toPlainString();
		}
		return amount.stripTrailingZeros().toPlainString();
	}

	private boolean hasText(String value) {
		return value != null && !value.trim().isEmpty();
	}

	private String formatDisplayValue(String value) {
		if (!hasText(value)) {
			return null;
		}
		return value.trim().replace('_', ' ');
	}

	private BigDecimal parseBigDecimal(String value) {
		if (value == null || value.isBlank()) {
			return BigDecimal.ZERO;
		}
		try {
			return new BigDecimal(value.trim());
		} catch (NumberFormatException e) {
			return BigDecimal.ZERO;
		}
	}

	private BigDecimal roundUp(BigDecimal value) {
		return value.setScale(0, RoundingMode.CEILING);
	}
	
	private TransactionResponseItem toResponseItemForPageTransction(Transaction transaction, GenericHeader genericHeader,GetBankDetailsResponse getBankDetailsResponse) {
		TransactionResponseItem item = new TransactionResponseItem();
		item.setAprmntId(transaction.getAprmntId());
		item.setTrnscId(transaction.getTrnscId());
		item.setTrnsDate(transaction.getTrnsDate());
		item.setTrnsBy(transaction.getTrnsBy());
		item.setTrnsTender(parseList(transaction.getTrnsTender(), new TypeReference<List<PaymentTenderData>>() {
		}));
		item.setTrnsType(transaction.getTrnsType());
		item.setTrnsShrtDesc(transaction.getTrnsShrtDesc());
		item.setTrnsBnkAccnt(transaction.getTrnsBnkAccnt());
		item.setTrnsAmt(transaction.getTrnsAmt());
		item.setTrnsCurrency(transaction.getTrnsCurrency());
		item.setPymntId(transaction.getPymntId());
		item.setTrnsStatus(transaction.getTrnsStatus());
		item.setNoOfPerson(transaction.getNoOfPerson());
		item.setThirdPartyTrnsRef(transaction.getThirdPartyTrnsRef());
		item.setThirdPartyName(transaction.getThirdPartyName());
		item.setDueDetails(null); // TODO: restore from DueAmountDetails on reimplementation
		item.setCause(transaction.getCause().replace("_", " "));
		item.setBankInstrumentTenderDetails(parseList(transaction.getBankInstrumentTenderDetails(),
				new TypeReference<List<BankInstrumentTenderDetails>>() {
				}));
		item.setFlatId(transaction.getFlatId());
		item.setWorkListId(transaction.getWorkListId());
		item.setReceiptNumber(
				TRNS_STATUS_SUCCESS.equalsIgnoreCase(transaction.getTrnsStatus()) ? transaction.getReceiptNumber()
						: null);
		item.setCreatTs(transaction.getCreatTs());
		item.setCreatUsrId(transaction.getCreatUsrId());
		item.setLstUpdtTs(transaction.getLstUpdtTs());
		item.setLstUpdtUsrId(transaction.getLstUpdtUsrId());
//		List<PaymentEntity> payment = paymentRepository.findByPaymentIdAndAprmtId(transaction.getPymntId(),
//				transaction.getAprmntId());
//		if (!payment.isEmpty() && payment != null) {
//			item.setPaymentName(payment.get(0).getPaymentName());
//		}
		GetOwnerRequest request = new GetOwnerRequest();
		request.setGenericHeader(genericHeader);
		request.setFlatId(transaction.getFlatId());
//		GetOwnerResponse getOwnerResponse = profileServices.getOwner(request);
//		item.setOwnersName(getOwnerResponse.getProfile().stream()
//				.map(prfl -> genericService.fromJson(prfl.getPrflName(), Name.class).toString())
//				.collect(Collectors.toList()));
		
		if (!getBankDetailsResponse.getBankAccountDetails().isEmpty()) {
			Optional<BankAccountDetails> bankAccountDetails = getBankDetailsResponse.getBankAccountDetails().stream().filter(bnkaccount->transaction.getTrnsBnkAccnt().equals(bnkaccount.getBankDetailsID())).findFirst();
			if(bankAccountDetails.isPresent()) {
			String bankName = bankAccountDetails.get().getBankName().toUpperCase();
			String accountNumber = bankAccountDetails.get().getAccountNumber();
			if (bankName != null && bankName.length() >= 4 && accountNumber != null && accountNumber.length() >= 4) {
				item.setTrnsBnkAccnt(
						bankName.substring(0, 4) + "XXXX" + accountNumber.substring(accountNumber.length() - 4));
			}

		}
		}
		item.setNoOfHeads(transaction.getNoOfPerson());
		item.setExternalTransactionReferenceNumber(transaction.getThirdPartyTrnsRef());
		return item;
	}

	private TransactionResponseItem toResponseItem(Transaction transaction, GenericHeader genericHeader) {
		TransactionResponseItem item = new TransactionResponseItem();
		item.setAprmntId(transaction.getAprmntId());
		item.setTrnscId(transaction.getTrnscId());
		item.setTrnsDate(transaction.getTrnsDate());
		item.setTrnsBy(transaction.getTrnsBy());
		item.setTrnsTender(parseList(transaction.getTrnsTender(), new TypeReference<List<PaymentTenderData>>() {
		}));
		item.setTrnsType(transaction.getTrnsType());
		item.setTrnsShrtDesc(transaction.getTrnsShrtDesc());
		try {
			item.setTrnsFiles(parseList(transaction.getTrnsFiles(), new TypeReference<List<String>>() {
			}).stream().map(file -> googleDriveService.getFileFromDrive(file)).collect(Collectors.toList()));
		} catch (Exception e) {
			e.printStackTrace();
		}
		item.setTrnsBnkAccnt(transaction.getTrnsBnkAccnt());
		item.setTrnsAmt(transaction.getTrnsAmt());
		item.setTrnsCurrency(transaction.getTrnsCurrency());
		item.setPymntId(transaction.getPymntId());
		item.setTrnsStatus(transaction.getTrnsStatus());
		item.setNoOfPerson(transaction.getNoOfPerson());
		item.setThirdPartyTrnsRef(transaction.getThirdPartyTrnsRef());
		item.setThirdPartyName(transaction.getThirdPartyName());
		item.setDueDetails(null); // TODO: restore from DueAmountDetails on reimplementation
		item.setCause(transaction.getCause());
		item.setBankInstrumentTenderDetails(parseList(transaction.getBankInstrumentTenderDetails(),
				new TypeReference<List<BankInstrumentTenderDetails>>() {
				}));
		item.setFlatId(transaction.getFlatId());
		item.setWorkListId(transaction.getWorkListId());
		item.setReceiptNumber(
				TRNS_STATUS_SUCCESS.equalsIgnoreCase(transaction.getTrnsStatus()) ? transaction.getReceiptNumber()
						: null);
		item.setCreatTs(transaction.getCreatTs());
		item.setCreatUsrId(transaction.getCreatUsrId());
		item.setLstUpdtTs(transaction.getLstUpdtTs());
		item.setLstUpdtUsrId(transaction.getLstUpdtUsrId());
		List<PaymentEntity> payment = paymentRepository.findByPaymentIdAndAprmtId(transaction.getPymntId(),
				transaction.getAprmntId());
		if (!payment.isEmpty() && payment != null) {
			item.setPaymentName(payment.get(0).getPaymentName());
		}
		GetOwnerRequest request = new GetOwnerRequest();
		request.setGenericHeader(genericHeader);
		request.setFlatId(transaction.getFlatId());
		GetOwnerResponse getOwnerResponse = profileServices.getOwner(request);
		item.setOwnersName(getOwnerResponse.getProfile().stream()
				.map(prfl -> genericService.fromJson(prfl.getPrflName(), Name.class).toString())
				.collect(Collectors.toList()));
		GetBankDetailsRequest getBankDetailsRequest = new GetBankDetailsRequest();
		getBankDetailsRequest.setGenericHeader(genericHeader);
		getBankDetailsRequest.setBankDetailsID(transaction.getTrnsBnkAccnt());
		GetBankDetailsResponse getBankDetailsResponse = apartmentService.getBankDetails(getBankDetailsRequest);
		if (!getBankDetailsResponse.getBankAccountDetails().isEmpty()) {
			BankAccountDetails bankAccountDetails = getBankDetailsResponse.getBankAccountDetails().get(0);
			String bankName = bankAccountDetails.getBankName().toUpperCase();
			String accountNumber = bankAccountDetails.getAccountNumber();
			if (bankName != null && bankName.length() >= 4 && accountNumber != null && accountNumber.length() >= 4) {
				item.setTrnsBnkAccnt(
						bankName.substring(0, 4) + "XXXX" + accountNumber.substring(accountNumber.length() - 4));
			}

		}
		item.setNoOfHeads(transaction.getNoOfPerson());
		item.setExternalTransactionReferenceNumber(transaction.getThirdPartyTrnsRef());
		item.setDueDeatilsListOfTransaction(createTransactionDueDetails(transaction.getTrnscId(),transaction.getAprmntId(),transaction.getDueDetails(),false));
		return item;
	}
	
	public List<TransDueDetailsEntity> createTransactionDueDetails(
	        String transactionId,
	        String apartmentId,
	        String dueDetailsId,
	        boolean multiTrans) {

	    // For multiple transactions, return null
	    if (multiTrans) {
	        return null;
	    }

	    TransDueDetailsEntityId id = new TransDueDetailsEntityId();
	    id.setTransactionId(transactionId);
	    id.setAprmntId(apartmentId);
	    id.setDueId(dueDetailsId);

	    List<TransDueDetailsEntity> transDueDetailsList = new ArrayList<>();

	    transDueDetailsRepository.findById(id)
	            .ifPresent(transDueDetailsList::add);

	    return transDueDetailsList;
	}
	
	

	private <T> List<T> parseList(String json, TypeReference<List<T>> typeReference) {
		if (json == null || json.isBlank()) {
			return new ArrayList<>();
		}
		try {
			return genericService.fromJson(json, typeReference);
		} catch (Exception e) {
			return new ArrayList<>();
		}
	}

	public GetTransactionResponse getTransactionByPage(GetTransactionRequest request) {
		GetTransactionResponse response = new GetTransactionResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);

		List<Transaction> transactions = new ArrayList<>();
		String transactionId = request != null ? request.getTransactionId() : null;
		String aprmntId = request != null && request.getGenericHeader() != null
				? request.getGenericHeader().getApartmentId()
				: null;

		if (transactionId != null && !transactionId.isBlank()) {
			transactions = transactionRepository.findByAprmntIdAndTrnscId(aprmntId, transactionId);
		} else if (aprmntId != null && !aprmntId.isBlank()) {
			transactions = transactionRepository.findByAprmntId(aprmntId);
		}
		GetBankDetailsRequest getBankDetailsRequest = new GetBankDetailsRequest();
		getBankDetailsRequest.setGenericHeader(request.getGenericHeader());
		GetBankDetailsResponse getBankDetailsResponse = apartmentService.getBankDetails(getBankDetailsRequest);

		// List<TransactionResponseItem> transactionList = new ArrayList<>();
		List<TransactionResponseItem> transactionList = transactions.stream()
				.map(trns -> toResponseItemForPageTransction(trns, request.getGenericHeader(),getBankDetailsResponse)).collect(Collectors.toList());

//	for (Transaction transaction : transactions) {
//		transactionList.add(toResponseItem(transaction));
//	}

		response.setTransactionList(transactionList);
		if (transactionList.isEmpty()) {
			response.setMessage(SuccessMessage.SUCC_MESSAGE_42);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_42);
		} else {
			response.setMessage(SuccessMessage.SUCC_MESSAGE_41);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_41);
		}
		return response;
	}

	private Specification<Transaction> buildTransactionSpecification(GetTransactionByPageRequest request,
			String aprmntId) {
		return (root, query, cb) -> {
			List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();

			predicates.add(cb.equal(root.get("aprmntId"), aprmntId));

			if (request == null) {
				return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
			}

			if (hasText(request.getTransactionId())) {
				predicates.add(cb.equal(root.get("trnscId"), request.getTransactionId()));
			}

			if (request.getFromDate() != null) {
				LocalDateTime fromDateTime = request.getFromDate().toInstant().atZone(ZoneId.systemDefault())
						.toLocalDateTime();
				predicates.add(cb.greaterThanOrEqualTo(root.get("creatTs"), fromDateTime));
			}

			if (request.getToDate() != null) {
				LocalDateTime toDateTime = request.getToDate().toInstant().atZone(ZoneId.systemDefault())
						.toLocalDateTime().with(LocalTime.MAX);
				predicates.add(cb.lessThanOrEqualTo(root.get("creatTs"), toDateTime));
			}

			if (hasText(request.getTransactionStatus())) {
				predicates.add(cb.equal(root.get("trnsStatus"), request.getTransactionStatus()));
			}

			if (hasText(request.getTransactionType())) {
				predicates.add(cb.equal(root.get("trnsType"), request.getTransactionType()));
			}

			if (hasText(request.getCause())) {
				predicates.add(cb.equal(root.get("cause"), request.getCause()));
			}

			if (hasText(request.getFlatId())) {
				predicates.add(cb.equal(root.get("flatId"), request.getFlatId()));
			}

			if (hasText(request.getPaymentId())) {
				predicates.add(cb.equal(root.get("pymntId"), request.getPaymentId()));
			}

			return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
		};
	}

	private BigDecimal calculateTotalAmount(Specification<Transaction> baseSpec, String trnsType) {
		Specification<Transaction> amtSpec = baseSpec
				.and((root, query, cb) -> cb.equal(root.get("trnsStatus"), TRNS_STATUS_SUCCESS))
				.and((root, query, cb) -> cb.equal(root.get("trnsType"), trnsType));

		List<Transaction> transactions = transactionRepository.findAll(amtSpec);
		return transactions.stream().map(t -> {
			if (t.getTrnsAmt() == null || t.getTrnsAmt().isBlank()) {
				return BigDecimal.ZERO;
			}
			try {
				return new BigDecimal(t.getTrnsAmt().trim());
			} catch (NumberFormatException e) {
				return BigDecimal.ZERO;
			}
		}).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private record DefaulterAccumulator(String flatId, Map<String, DefaultPaymentAccumulator> defaultPaymentMap) {
		private DefaulterAccumulator(String flatId) {
			this(flatId, new LinkedHashMap<>());
		}
	}

	private static final class DefaultPaymentAccumulator {
		private final String paymentId;
		private final String paymentName;
		private final String paymentCapita;
		private BigDecimal totalDue = BigDecimal.ZERO;
		private BigDecimal penalty = BigDecimal.ZERO;
		private LocalDate lastDueDate;
		private int selectedCyclePriority;

		private DefaultPaymentAccumulator(String paymentId, String paymentName, String paymentCapita) {
			this.paymentId = paymentId;
			this.paymentName = paymentName;
			this.paymentCapita = paymentCapita;
		}

		private String paymentId() {
			return paymentId;
		}

		private String paymentName() {
			return paymentName;
		}

		private String paymentCapita() {
			return paymentCapita;
		}

		private BigDecimal totalDue() {
			return totalDue;
		}

		private BigDecimal penalty() {
			return penalty;
		}

		private LocalDate lastDueDate() {
			return lastDueDate;
		}

		private void addDue(DueAmountDetailsEntity due) {
			if (due == null) {
				return;
			}
			int cyclePriority = resolveCyclePriority(due.getCollectionCycle());
			if (cyclePriority < selectedCyclePriority) {
				return;
			}
			if (cyclePriority > selectedCyclePriority) {
				totalDue = BigDecimal.ZERO;
				penalty = BigDecimal.ZERO;
				lastDueDate = null;
				selectedCyclePriority = cyclePriority;
			}
			totalDue = totalDue.add(parseAmount(due.getTotalAmount()));
			penalty = penalty.add(parseAmount(due.getFineAmount()));
			trackLastDueDate(due.getDueDate());
		}

		private BigDecimal parseAmount(String value) {
			if (value == null || value.isBlank()) {
				return BigDecimal.ZERO;
			}
			try {
				return new BigDecimal(value.trim());
			} catch (NumberFormatException exception) {
				return BigDecimal.ZERO;
			}
		}

		private static int resolveCyclePriority(String cycle) {
			String normalizedCycle = normalizeCycle(cycle);
			switch (normalizedCycle) {
			case "YEARLY":
				return 4;
			case "HALF_YEARLY":
				return 3;
			case "QUARTERLY":
				return 2;
			case "MONTHLY":
				return 1;
			default:
				return 0;
			}
		}

		private static String normalizeCycle(String cycle) {
			if (cycle == null) {
				return "";
			}
			String normalized = cycle.trim().toUpperCase(Locale.ENGLISH).replace('-', '_').replace(' ', '_');
			if ("HALFYEARLY".equals(normalized)) {
				return "HALF_YEARLY";
			}
			if ("QUATERLY".equals(normalized)) {
				return "QUARTERLY";
			}
			if ("MONTLY".equals(normalized)) {
				return "MONTHLY";
			}
			return normalized;
		}

		private void trackLastDueDate(LocalDate dueDate) {
			if (dueDate == null) {
				return;
			}
			if (lastDueDate == null || dueDate.isAfter(lastDueDate)) {
				lastDueDate = dueDate;
			}
		}
	}

	public void uploadTransactionFilesToDrive(String flatId) {

		List<Transaction> transactions;
		if (flatId == null || flatId.isBlank()) {
			transactions = transactionRepository.findAll();
		} else {
			transactions = transactionRepository.findByFlatId(flatId);
		}

		if (transactions == null || transactions.isEmpty()) {
			return;
		}

		for (Transaction transaction : transactions) {

			try {

				String trnsFilesJson = transaction.getTrnsFiles();
				flatId = transaction.getFlatId();
				// No files associated with this transaction
				if (trnsFilesJson == null || trnsFilesJson.isBlank()) {
					continue;
				}

				// Convert JSON string -> List<String>
				List<String> trnsFiles = genericService.fromJson(trnsFilesJson, new TypeReference<List<String>>() {
				});

				if (trnsFiles == null || trnsFiles.isEmpty()) {
					LOGGER.info("No Transaction File Available For TransctionID {}", transaction.getTrnscId());
					continue;
				}

				List<String> uploadedFiles = new ArrayList<>();
				String fileType = SecuraConstants.FILE_TYPE_TRANSACTION;
				String apartmentId = transaction.getAprmntId();
				if (trnsFiles.size() > 1) {
					for (String fileData : trnsFiles) {
						int i = 1;
						if (fileData == null || fileData.isBlank()) {
							continue;
						}
						String uniqueId = transaction.getTrnscId() + "_" + i;
						try {
							String drivePath = googleDriveService.uploadDataToDrive(fileData, fileType, uniqueId,
									apartmentId, flatId);
							LOGGER.info("Transaction File Uploaded For Flat {} and Transaction Id:{}", flatId,
									uniqueId);

							if (drivePath != null && !drivePath.isBlank()) {
								uploadedFiles.add(drivePath);
							}
						} catch (Exception e) {
							LOGGER.error("Data Couldn't Uploaded for Flat ID {} and Transaction Id:{} Cause:{}", flatId,
									uniqueId, e.getMessage(), e);
						}

						i++;
					}
				} else {
					String uniqueId = transaction.getTrnscId();
					try {
						String drivePath = googleDriveService.uploadDataToDrive(trnsFiles.get(0), fileType, uniqueId,
								apartmentId, flatId);
						LOGGER.info("Transaction File Uploaded For Flat {} and Transaction Id:{}", flatId, uniqueId);
						if (drivePath != null && !drivePath.isBlank()) {
							uploadedFiles.add(drivePath);
						}
					} catch (Exception e) {
						LOGGER.error("Data Couldn't Uploaded for Flat ID {} and Transaction Id:{} Cause:{}", flatId,
								uniqueId, e.getMessage(), e);
					}
				}
				if (!uploadedFiles.isEmpty()) {
					String updatedTrnsFiles = genericService.toJson(uploadedFiles);

					// Update transaction
					transaction.setTrnsFiles(updatedTrnsFiles);

					// Save transaction
					transactionRepository.save(transaction);
				}

			} catch (Exception e) {

				// Log transaction information and continue with next transaction
				e.printStackTrace();
			}
		}
	}

	public void downloadTransactionFilesToLocal() {

		String rootPath = "C:\\Users\\user\\Desktop\\DNFT\\Transaction_File_prod_secura";

		List<Transaction> transactions = transactionRepository.findAll();// transactionRepository.findByTrnsStatus("SUCCESS");;

		if (transactions == null || transactions.isEmpty()) {
			return;
		}

		TypeReference<List<String>> typeReference = new TypeReference<List<String>>() {
		};

		for (Transaction transaction : transactions) {

			try {

				String flatId = transaction.getFlatId();
				String trnsFilesJson = transaction.getTrnsFiles();

				// Validate flat ID
				if (flatId == null || flatId.isBlank()) {
					continue;
				}

				// Validate transaction files
				if (trnsFilesJson == null || trnsFilesJson.isBlank()) {
					continue;
				}

				// Convert JSON -> List<String>
				List<String> trnsFiles = genericService.fromJson(trnsFilesJson, typeReference);

				if (trnsFiles == null || trnsFiles.isEmpty()) {
					continue;
				}

				// Create flat folder
				Path flatFolder = Paths.get(rootPath, flatId);

				Files.createDirectories(flatFolder);

				int fileNumber = 1;

				for (String base64Data : trnsFiles) {

					if (base64Data == null || base64Data.isBlank()) {
						continue;
					}

					try {

						// Handle data URL format:
						// data:image/png;base64,XXXXXXXX
						String imageData = base64Data;

						String extension = ".jpg";

						if (base64Data.startsWith("data:")) {

							int commaIndex = base64Data.indexOf(",");

							if (commaIndex != -1) {

								String metadata = base64Data.substring(0, commaIndex);

								imageData = base64Data.substring(commaIndex + 1);

								if (metadata.contains("image/png")) {
									extension = ".png";
								} else if (metadata.contains("image/jpeg")) {
									extension = ".jpg";
								} else if (metadata.contains("image/jpg")) {
									extension = ".jpg";
								} else if (metadata.contains("image/gif")) {
									extension = ".gif";
								} else if (metadata.contains("image/webp")) {
									extension = ".webp";
								}
							}
						}

						// Remove possible whitespace/new lines
						imageData = imageData.replaceAll("\\s+", "");

						// Decode Base64
						byte[] imageBytes = Base64.getDecoder().decode(imageData);

						// Create filename
						String fileName = "transaction_" + transaction.getTrnscId() + "_" + fileNumber + extension;

						Path filePath = flatFolder.resolve(fileName);

						// Write image
						Files.write(filePath, imageBytes, StandardOpenOption.CREATE,
								StandardOpenOption.TRUNCATE_EXISTING);

						fileNumber++;

						System.out.println("File created: " + filePath);

					} catch (IllegalArgumentException e) {

						System.err.println("Invalid Base64 data for transaction ID: " + transaction.getTrnscId());

					} catch (IOException e) {

						System.err.println("Error writing file for transaction ID: " + transaction.getTrnscId());

						e.printStackTrace();
					}
				}

			} catch (Exception e) {

				System.err.println("Error processing transaction ID: " + transaction.getTrnscId());

				e.printStackTrace();
			}
		}
	}

	@Autowired
	Tesseract tesseract;

	public ExternalTransactionDetails extractTransactionIdFromBase64(String base64String) {
		// base64String=googleDriveService.getFileFromDrive(base64String);
		// 1. Strip MIME-type prefix if sent from a web frontend (e.g.,
		// "data:image/jpeg;base64,")
		String TXN_REGEX = "(?i)(?:UTR|Ref\\.?\\s*No|Tr\\.?\\s*ID|Transaction\\s*ID)[\\s:]*([A-Z0-9]+)";
		Pattern UTR_PATTERN = Pattern.compile("(?i)UTR[^a-zA-Z0-9]*([A-Z0-9]{8,})");
		Pattern TXN_PATTERN = Pattern.compile("(?i)Transaction\\s*ID[^a-zA-Z0-9]*([A-Z0-9]{8,})");
		Pattern REF_PATTERN = Pattern.compile("(?i)(?:Ref\\.?\\s*No|Tr\\.?\\s*ID)[^a-zA-Z0-9]*([A-Z0-9]{8,})");

		Pattern PATTERN = Pattern.compile(TXN_REGEX);

		ExternalTransactionDetails details = new ExternalTransactionDetails();
		if (base64String != null && base64String.contains(",")) {
			base64String = base64String.split(",")[1];
		}

		try {
			byte[] imageBytes = Base64.getDecoder().decode(base64String);
			ByteArrayInputStream bais = new ByteArrayInputStream(imageBytes);
			BufferedImage image = ImageIO.read(bais);

			if (image == null) {
				details.setRawText("Error: Could not decode Base64 string.");
				return details;
			}

			// Perform OCR
			String extractedText = tesseract.doOCR(image);
			details.setRawText(extractedText);

			// 2. Extract UTR independently
			Matcher utrMatcher = UTR_PATTERN.matcher(extractedText);
			if (utrMatcher.find()) {
				details.setUtr(utrMatcher.group(1));
			}

			// 3. Extract Transaction ID independently
			Matcher txnMatcher = TXN_PATTERN.matcher(extractedText);
			if (txnMatcher.find()) {
				details.setTransactionId(txnMatcher.group(1));
			}

			// 4. Extract Reference/Tr. ID independently
			Matcher refMatcher = REF_PATTERN.matcher(extractedText);
			if (refMatcher.find()) {
				details.setReferenceNumber(refMatcher.group(1));
			}

		} catch (IllegalArgumentException | IOException e) {
			details.setRawText("Error processing image stream: " + e.getMessage());
		} catch (TesseractException e) {
			details.setRawText("OCR Error: " + e.getMessage());
		}

		return details;
	}

	public void updateExternalTransactionIdIntransaction(String flatId) {
		List<Transaction> transactions;

		// 1. Fetch transactions based on flatId presence
		if (flatId != null) {
			logger.info("Fetching transactions for Flat ID: {}", flatId);
			transactions = transactionRepository.findByFlatId(flatId);
		} else {
			logger.info("No Flat ID provided. Fetching all transactions.");
			transactions = transactionRepository.findAll();
		}
		
		logger.info("Total Trasnctions: {}", transactions.size());
		LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(90);
		LocalDateTime now = LocalDateTime.now();

		 transactions = transactions.stream()
		        .filter(transaction ->
		                transaction.getCreatTs() != null
		                && !transaction.getCreatTs().isBefore(sevenDaysAgo)
		                && !transaction.getCreatTs().isAfter(now)
		        )
		        .collect(Collectors.toList());
		 logger.info("Filtered Trasnctions: {}", transactions.size());
		// 2. Iterate through the transactions
		for (Transaction transaction : transactions) {
			try {
				// Assuming the JSON string is a property of the transaction entity
				String trnsFilesJson = transaction.getTrnsFiles();
				String thirdPartyTrnsRef = transaction.getThirdPartyTrnsRef();
				if (StringUtils.hasText(thirdPartyTrnsRef)) {
					logger.info("ThirdPartyTrnsRef Already Availble for Transaction ID: {}, Flat Id:{}",
							transaction.getTrnscId(), transaction.getFlatId());
					continue;
				}
				if (!StringUtils.hasText(trnsFilesJson)) {
					logger.info("No transaction files JSON found for Transaction ID: {}, Flat Id:{}",
							transaction.getTrnscId(), transaction.getFlatId());
					continue;
				}

				List<String> trnsFiles = genericService.fromJson(trnsFilesJson, new TypeReference<List<String>>() {
				});

				if (trnsFiles != null && !trnsFiles.isEmpty()) {
					boolean isUpdated = false;

					// 3. Iterate through each file in the transaction
					for (String trnsFile : trnsFiles) {
						try {
							logger.info("Processing file: {} for Transaction ID: {}, Flat Id:{}", trnsFile,
									transaction.getTrnscId(), transaction.getFlatId());

							// Fetch Base64 from Google Drive
							String base64String = googleDriveService.getFileFromDrive(trnsFile);

							if (!StringUtils.hasText(base64String)) {
								logger.warn("Received empty base64 string from Google Drive for file: {}", trnsFile);
								continue;
							}

							// Extract OCR details
							ExternalTransactionDetails details = extractTransactionIdFromBase64(base64String);

							// 4. Check priority constraints (UTR > Transaction ID > Reference Number)
							if (StringUtils.hasText(details.getUtr())) {
								transaction.setThirdPartyTrnsRef(details.getUtr());
								isUpdated = true;
							} else if (StringUtils.hasText(details.getTransactionId())) {
								transaction.setThirdPartyTrnsRef(details.getTransactionId());
								isUpdated = true;
							} else if (StringUtils.hasText(details.getReferenceNumber())) {
								transaction.setThirdPartyTrnsRef(details.getReferenceNumber());
								isUpdated = true;
							}

							// 5. Save and break if successfully found
							if (isUpdated) {
								transactionRepository.save(transaction);
								logger.info(
										"Successfully updated Transaction ID: {} , Flat Id:{} with ThirdPartyTrnsRef: {}",
										transaction.getTrnscId(), transaction.getFlatId(),
										transaction.getThirdPartyTrnsRef());
								break; // Stop checking further files for this specific transaction
							} else {
								logger.info(
										"No matching external reference found in file: {} for Transaction ID: {} , Flat Id:{}",
										trnsFile, transaction.getTrnscId(), transaction.getFlatId());
							}

						} catch (Exception e) {
							logger.error("Error processing file: {} for Transaction ID: {} , Flat Id:{}", trnsFile,
									transaction.getTrnscId(), transaction.getFlatId(), e);
						}
					}
				}
			} catch (Exception e) {
				logger.error("Error processing Transaction ID: {}, Flat Id:{}", transaction.getTrnscId(),
						transaction.getFlatId(), e);
			}
		}
		logger.info("Completed updateExternalTransactionIdIntransaction job.");
	}

	public UpdateTransactionRefResponse updateExternalTransactionRef(
			UpdateTransactionRefRequest updateTransactionRefRequest) {
		try {
			List<Transaction> transactions = transactionRepository.findByAprmntIdAndTrnscId(
					updateTransactionRefRequest.getGenericHeader().getApartmentId(),
					updateTransactionRefRequest.getTransactionId());
			if (transactions.size() > 1) {
				throw new BusinessException(ErrorMessage.ERR_MESSAGE_33, ErrorMessageCode.ERR_MESSAGE_33);
			}
			if (!transactions.isEmpty()) {
				Transaction transaction = transactions.get(0);
				transaction.setThirdPartyTrnsRef(updateTransactionRefRequest.getThirdPartyTrnsRef());

				transactionRepository.save(transaction);
				logger.info("Successfully updated ThirdPartyTrnsRef for Transaction ID: {}",
						updateTransactionRefRequest.getTransactionId());

				return new UpdateTransactionRefResponse("Transaction reference updated successfully", "SUCCESS_200");
			} else {
				logger.warn("Transaction ID: {} not found", updateTransactionRefRequest.getTransactionId());
				return new UpdateTransactionRefResponse("Transaction not found", "ERR_404");
			}
		} catch (Exception e) {
			logger.error("Error updating transaction reference for Transaction ID: {}",
					updateTransactionRefRequest.getTransactionId(), e);
			return new UpdateTransactionRefResponse("Internal server error during update", "ERR_500");
		}
	}

	public GetPaymentDetailsResponse getPaymentDetailsData(GetPaymentDetailsRequest request) {
		LOGGER.info("getPaymentDetailsData called");
		GetPaymentDetailsResponse response = new GetPaymentDetailsResponse();
		response.setGenericHeader(request != null ? request.getGenericHeader() : null);

		String aprmntId = request != null && request.getGenericHeader() != null
				? request.getGenericHeader().getApartmentId()
				: null;

		if (!hasText(aprmntId)) {
			LOGGER.warn("getPaymentDetailsData: apartmentId is missing in request");
			response.setMessage(ErrorMessage.ERR_MESSAGE_05);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_05);
			return response;
		}

		String paymentId = request != null ? request.getPaymentId() : null;
		String paymentName = request != null ? request.getPaymentName() : null;

		List<Transaction> transactions = new ArrayList<>();
		List<TransDueDetailsEntity> transDueDetailsList = new ArrayList<>();

		if (hasText(paymentId)) {
			LOGGER.info("getPaymentDetailsData: fetching by paymentId={}, aprmntId={}", paymentId, aprmntId);
			transactions = transactionRepository.findByAprmntIdAndPymntIdAndTrnsStatus(aprmntId, paymentId,
					TRNS_STATUS_SUCCESS);
			transDueDetailsList = transDueDetailsRepository.findByPaymentIdAndAprmntId(paymentId, aprmntId);
			response.setPaymentDetail(paymentRepository
					.findByPaymentIdAndAprmtId(paymentId, request.getGenericHeader().getApartmentId()).get(0));
		} else if (hasText(paymentName)) {
			LOGGER.info("getPaymentDetailsData: fetching by paymentName={}, aprmntId={}", paymentName, aprmntId);
			List<String> paymentIds = transDueDetailsRepository
					.findDistinctPaymentIdsByPaymentNameAndAprmntId(paymentName, aprmntId);
			if (paymentIds == null || paymentIds.isEmpty()) {
				LOGGER.info("getPaymentDetailsData: no paymentIds found for paymentName={}", paymentName);
				response.setCompletedPaymentDetails(new ArrayList<>());
				response.setTotalCollection(BigDecimal.ZERO);
				response.setMessage(SuccessMessage.SUCC_MESSAGE_65);
				response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_65);
				return response;
			}
			if (paymentIds.size() == 1) {
				response.setPaymentDetail(paymentRepository
						.findByPaymentIdAndAprmtId(paymentIds.get(0), request.getGenericHeader().getApartmentId())
						.get(0));
			}
			transactions = transactionRepository.findByAprmntIdAndPymntIdInAndTrnsStatus(aprmntId, paymentIds,
					TRNS_STATUS_SUCCESS);
			transDueDetailsList = transDueDetailsRepository.findByPaymentIdInAndAprmntId(paymentIds, aprmntId);
		} else {
			LOGGER.warn("getPaymentDetailsData: neither paymentId nor paymentName provided");
			response.setMessage(ErrorMessage.ERR_MESSAGE_05);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_05);
			return response;
		}

		List<CompletedPaymentDetails> completedPaymentDetailsList = new ArrayList<>();
		for (Transaction transaction : transactions) {
			try {
				CompletedPaymentDetails detail = buildCompletedPaymentDetails(transaction, transDueDetailsList);
				if (detail != null) {
					completedPaymentDetailsList.add(detail);
				}
			} catch (Exception e) {
				LOGGER.error("getPaymentDetailsData: error building details for transactionId={}",
						transaction.getTrnscId(), e);
			}
		}

		BigDecimal totalCollection = completedPaymentDetailsList.stream().map(d -> {
			try {
				return new BigDecimal(d.getTransactionAmount());
			} catch (Exception e) {
				return BigDecimal.ZERO;
			}
		}).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal totalNoOfHeads = completedPaymentDetailsList.stream().map(d -> {
			try {
				return new BigDecimal(d.getNoOfHead());
			} catch (Exception e) {
				return BigDecimal.ZERO;
			}
		}).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (totalNoOfHeads.compareTo(BigDecimal.ONE) > 0) {
			completedPaymentDetailsList = updateCompletedPayment(completedPaymentDetailsList);
		}

		completedPaymentDetailsList.sort((a, b) -> {
			String flatA = a.getFlatId() != null ? a.getFlatId() : "";
			String flatB = b.getFlatId() != null ? b.getFlatId() : "";
			return flatA.compareToIgnoreCase(flatB);
		});

		response.setCompletedPaymentDetails(completedPaymentDetailsList);
		response.setTotalCollection(totalCollection);
		response.setTotalNoOfPerson(totalNoOfHeads);

		if (completedPaymentDetailsList.isEmpty()) {
			LOGGER.info("getPaymentDetailsData: no completed payment details found");
			response.setMessage(SuccessMessage.SUCC_MESSAGE_65);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_65);
		} else {
			LOGGER.info("getPaymentDetailsData: returning {} records, totalCollection={}",
					completedPaymentDetailsList.size(), totalCollection);
			response.setMessage(SuccessMessage.SUCC_MESSAGE_64);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_64);
		}
		return response;
	}

	private CompletedPaymentDetails buildCompletedPaymentDetails(Transaction transaction,
			List<TransDueDetailsEntity> transDueDetailsList) {
		if (transaction == null || !hasText(transaction.getDueDetails())) {
			return null;
		}
		String dueId = transaction.getDueDetails();
		if (!hasText(dueId)) {
			LOGGER.debug("buildCompletedPaymentDetails: could not extract dueId from dueDetails={}",
					transaction.getDueDetails());
			return null;
		}
		TransDueDetailsEntity matchedDue = transDueDetailsList.stream().filter(d -> dueId.equals(d.getDueId())
				&& transaction.getTrnscId() != null && transaction.getTrnscId().equals(d.getTransactionId()))
				.findFirst().orElse(null);
		if (matchedDue == null) {
			LOGGER.debug(
					"buildCompletedPaymentDetails: no matching TransDueDetailsEntity for transactionId={}, dueId={}",
					transaction.getTrnscId(), dueId);
			return null;
		}

		List<String> tenderList = parseList(transaction.getTrnsTender(), new TypeReference<List<PaymentTenderData>>() {
		}).stream().map(tndr -> getTederDetailsForCompletedPayment(tndr)).filter(Objects::nonNull)
				.collect(Collectors.toList());

		CompletedPaymentDetails detail = new CompletedPaymentDetails();
		detail.setPaymentId(matchedDue.getPaymentId());
		detail.setPaymentName(matchedDue.getPaymentName());
		detail.setTransactionId(transaction.getTrnscId());
		detail.setFlatId(transaction.getFlatId());
		detail.setTenderList(tenderList);
		detail.setTransactionDate(transaction.getTrnsDate());
		detail.setCycleOfPayment(matchedDue.getCollectionCycle());
		detail.setDueAmount(matchedDue.getAmount());
		detail.setDiscount(matchedDue.getDiscountedAmount());
		detail.setPenalty(matchedDue.getFineAmount());
		detail.setRoundUpAmount(matchedDue.getRoundUpAmount());
		detail.setTransactionAmount(transaction.getTrnsAmt());
		detail.setThirdPartyTransactionNumber(transaction.getThirdPartyTrnsRef());
		detail.setNoOfHead(transaction.getNoOfPerson());
		detail.setInvoiceNo(transaction.getReceiptNumber());
		detail.setDueEndDate(matchedDue.getDueEndDate());
		detail.setDueStartDate(matchedDue.getDueStartDate());
		return detail;

	}

	private List<CompletedPaymentDetails> updateCompletedPayment(
			List<CompletedPaymentDetails> completedPaymentDetailsList) {
		Map<String, List<CompletedPaymentDetails>> groupedByFlat = completedPaymentDetailsList.stream()
				.collect(Collectors.groupingBy(CompletedPaymentDetails::getFlatId));
		List<CompletedPaymentDetails> noClubbingRequiredList = groupedByFlat.values().stream()
				.filter(list -> list.size() == 1).flatMap(List::stream).collect(Collectors.toList());

		List<CompletedPaymentDetails> result = groupedByFlat.values().stream()
				// Only flats having more than one transaction
				.filter(list -> list.size() > 1).map(list -> {

					CompletedPaymentDetails first = list.get(0);

					BigDecimal transactionAmount = list.stream().map(CompletedPaymentDetails::getTransactionAmount)
							.filter(Objects::nonNull).map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);

					BigDecimal discount = list.stream().map(CompletedPaymentDetails::getDiscount)
							.filter(Objects::nonNull).map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);

					BigDecimal penalty = list.stream().map(CompletedPaymentDetails::getPenalty).filter(Objects::nonNull)
							.map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);

					BigDecimal roundUpAmount = list.stream().map(CompletedPaymentDetails::getRoundUpAmount)
							.filter(Objects::nonNull).map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add);

					int noOfHead = list.stream().map(CompletedPaymentDetails::getNoOfHead).filter(Objects::nonNull)
							.mapToInt(Integer::parseInt).sum();

					// Pick any transaction ID and append occurrence - 1
					String transactionId = first.getTransactionId() + "+" + (list.size() - 1);

					CompletedPaymentDetails aggregated = new CompletedPaymentDetails();

					aggregated.setPaymentId(first.getPaymentId());
					aggregated.setPaymentName(first.getPaymentName());
					aggregated.setTransactionId(transactionId);
					aggregated.setFlatId(first.getFlatId());
					aggregated.setTenderList(first.getTenderList());
					aggregated.setTransactionDate(first.getTransactionDate());
					aggregated.setCycleOfPayment(first.getCycleOfPayment());
					aggregated.setDueAmount(first.getDueAmount());
					aggregated.setTransactionAmount(transactionAmount.toPlainString());
					aggregated.setDiscount(discount.toPlainString());
					aggregated.setPenalty(penalty.toPlainString());
					aggregated.setRoundUpAmount(roundUpAmount.toPlainString());
					aggregated.setNoOfHead(String.valueOf(noOfHead));

					aggregated.setThirdPartyTransactionNumber(first.getThirdPartyTransactionNumber());

					return aggregated;
				}).collect(Collectors.toList());
		result.addAll(noClubbingRequiredList);
		return result;
	}

	/**
	 * Extracts the dueId from the composite dueDetails key stored in the
	 * transaction. Expected format:
	 * "<dueId>_<collectionCycle>_<flatArea>_<dueDate>" where dueId is the prefix
	 * before the first underscore character.
	 */
	private String getTederDetailsForCompletedPayment(PaymentTenderData paymentTenderData) {
		StringBuilder tenderData = new StringBuilder();
		tenderData = tenderData.append(paymentTenderData.getTenderName().replace("_", " "));
		tenderData = tenderData.append(" ");
		tenderData = tenderData.append("₹");
		tenderData = tenderData.append(paymentTenderData.getAmountPaid());
		return tenderData.toString();
	}

}
