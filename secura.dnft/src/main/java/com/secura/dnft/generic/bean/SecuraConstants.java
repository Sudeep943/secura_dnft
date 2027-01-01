package com.secura.dnft.generic.bean;

public interface SecuraConstants {

	public final String BOOKING_CONST_STATUS_CANCELLED="CANCELLED" ;
	public final String BOOKING_CONST_STATUS_APPROVED="APPROVED" ;
	public final String BOOKING_CONST_STATUS_REJECTED="REJECTED" ;
	public final String BOOKING_CONST_STATUS_REQUEST_RECEIVED="REQUEST RECEIVED" ;
	public final String STATUS_ACTIVE="ACTIVE" ;
	public final String STATUS_INACTIVE="INACTIVE" ;
	
	
	public final String ACCESS_ADMIN="ADMIN" ;

	public final String RECIPT_TYPE_BOOKING="BOOKING" ;
	public final String RECEIPT_TYPE_BOOKING=RECIPT_TYPE_BOOKING ;
	public final String RECEIPT_TYPE_PAYMENT="PAYMENT" ;
	
	public final String WORKLIST_STATUS_PENDING="PENDING" ;
	public final String WORKLIST_STATUS_COMPLETE="COMPLETE" ;
	public final String WORKLIST_STATUS_CANCELLED="CANCELLED" ;
	public final String WORKLIST_ASSIGNMENT_STATUS_ACTIVE="ACTIVE" ;
	public final String WORKLIST_ASSIGNMENT_STATUS_TRANSFERRED="TRANSFERRED" ;
	public final String WORKLIST_ASSIGNMENT_STATUS_TRANSFERED=WORKLIST_ASSIGNMENT_STATUS_TRANSFERRED ;
	public final String WORKLIST_TYPE_TRANSACTION_REVIEW="TRANSACTION REVIEW" ;
	public final String WORKLIST_TYPE_BOOKING_REVIEW="BOOKING REVIEW" ;
	public final String WORKLIST_TYPE_TICKET_REVIEW="TICKET REVIEW" ;
	public final String WORKLIST_TYPE_VENDOR_REVIEW="VENDOR REVIEW" ;
	public final String WORKLIST_TYPE_TENANT_REVIEW="TENANT REVIEW" ;
	public final String WORKLIST_TYPE_EMPLOYEE_REVIEW="EMPLOYEE REVIEW" ;


	
	public final String WORKLIST_TYPE_BOOKING="BOOKING" ;
	public final String WORKLIST_TYPE_PAYMENT="PAYMENT" ;
	public final String WORKLIST_TYPE_TRANSACTION="TRANSACTION" ;
	
	public final String PROFILE_ID_PREFIX="PRFL" ;
	
	public final String PROFILE_STATUS_ACTIVE="ACTIVE" ;
	public final String PROFILE_STATUS_INACTIVE="INACTIVE" ;
	
	
	public final String PROFILE_TYPE_OWNER="OWNER" ;
	public final String PROFILE_TYPE_TENANT="TENANT" ;
	public final String PROFILE_TYPE_MEMBER="MEMBER" ;
	public final String PROFILE_TYPE_STAFF="STAFF" ;
	
	public final String NOTICE_ID_PREFIX="NOTC" ;
	public final String NOTICE_DOC_TYPE="PDF" ;
	public final String NOTICE_DOC_FOR="NOTICE" ;
	public final String LEDGER_DOC_FOR="LEDGER" ;
	
	public final String NOTICE_OPERATION_SAVE="SAVE" ;
	public final String NOTICE_OPERATION_DELETE="DELETE" ;
	public final String NOTICE_OPERATION_PUBLISH="PUBLISH" ;

	
	
	public final String PAYMENT_ID_PREFIX="PMNT" ;
	public final String PAYMENT_CURRENCY="INR" ;
	public final String PAYMENT_STATUS_CREATED="CREATED" ;
	public final String PAYMENT_STATUS_ACTIVE="ACTIVE" ;
	public final String PAYMENT_STATUS_CANCLLED="CANCLLED" ;
	public final String PAYMENT_STATUS_COMPLETED="COMPLETED" ;
	public final String TRANSACTION_TYPE_CREDIT="CREDIT" ;
	public final String TENDER_ONLINE="Online" ;
	public final String TRANSACTION_STATUS_PENDING="PENDING" ;
	public final String TRANSACTION_STATUS_SUCCESS="SUCCESS" ;
	public final String TRANSACTION_STATUS_FAILED="FAILED" ;
	public final String TRANSACTION_STATUS_ON_HOLD="ON HOLD" ;
	public final String TRANSACTION_TENDER_ONLINE=TENDER_ONLINE ;
	public final String TRANSACTION_TENDER_CASH="CASH" ;
	public final String TRANSACTION_TENDER_OFFLINE_BANK_TRANSFER="OFFLINE_BANK_TRANSFER" ;
	public final String TRANSACTION_THIRD_PARTY_RAZOR_PAY="RAZOR PAY" ;
	public final String TRANSACTION_THIRD_PARTY_ATOMS="ATOMS" ;
	public final String TRANSACTION_CAUSE_MAINTENANCE="MAINTENANCE" ;
	public final String TRANSACTION_CAUSE_EVENT="FESTIVAL_FUND" ;
	public final String TRANSACTION_CAUSE_OTHERS="OTHERS" ;
	public final String ACTION_APPROVE="APPROVE" ;
	public final String ACTION_REJECT="REJECT" ;
	public final String ERROR_INVALID_WORKLIST_TYPE="Select correct Worklist for Transaction review." ;
	public final String ERROR_INVALID_WORKLIST_TYPE_CODE="INVALID_WORKLIST_TYPE" ;
	
	public final String PAYMENT_CYCLE_MONTHLY="MONTHLY" ;
	public final String PAYMENT_CYCLE_QUATERLY="QUATERLY" ;
	public final String PAYMENT_CYCLE_HALF_YEARLY="HALF YEARLY" ;
	public final String PAYMENT_CYCLE_YEARLY="YEARLY" ;
	public final String PAYMENT_CYCLE_ONCE="ONCE" ;

	public final String DISC_FN_TYPE_DISCOUNT = "DISCOUNT";
	public final String DISC_FN_TYPE_FINE = "FINE";
	public final String DISC_FN_MODE_AMOUNT = "AMOUNT";
	public final String DISC_FN_MODE_PERCENTAGE = "PERCENTAGE";
	public final String DISC_FN_CYCLE_TYPE_SIMPLE = "SIMPLE";
	public final String DISC_FN_CYCLE_TYPE_CUMULATIVE = "CUMULATIVE";
	public final String DISC_FN_CYCLE_TYPE_CUMMULATIVE = "CUMMULATIVE";
	public final String DISC_FN_CYCLE_TYPE_CUMMILATIVE = "CUMMILATIVE";
	public final String DISC_FN_CYCLE_TYPE_CUMILATIVE = "CUMILATIVE";
	public final String DISC_FN_CYCLE_DAILY = "DAILY";
	public final String DISC_FN_CYCLE_MONTHLY = "MONTHLY";
	public final String DISC_FN_CYCLE_MONTHLY_MISSPELLED = "MONTLY";
	public final String DISC_FN_CYCLE_QUARTERLY = "QUARTERLY";
	public final String DISC_FN_CYCLE_QUARTERLY_MISSPELLED = "QUATERLY";
	public final String DISC_FN_CYCLE_HALF_YEARLY = "HALF YEARLY";
	public final String DISC_FN_CYCLE_HALFYEARLY = "HALFYEARLY";
	public final String DISC_FN_CYCLE_HALF_DASH_YEARLY = "HALF-YEARLY";
	public final String DISC_FN_CYCLE_FIXED = "FIXED";
	public final String DISC_FN_CYCLE_YEARLY = "YEARLY";

	public final String DISC_FIN_STATUS_ACTIVE = "Active";
	public final String DISC_FIN_STATUS_INACTIVE = "InActive";

	public final String ADD_OWNER="ADD_OWNER" ;
	public final String ADD_TENANT="ADD_TENANT" ;
	public final String REMOVE_TENANT="REMOVE_OWNER" ;
	public final String REMOVE_OWNER="REMOVE_TENANT" ;
	
	public final String FILE_TYPE_NOTICE="NOTICE" ;
	public final String FILE_TYPE_TRANSACTION="TRANSACTION" ;
	
	public final String PAYMENT_COLLECTION_MODE_PRE="PRE" ;
	public final String PAYMENT_COLLECTION_MODE_POST="POST" ;
	
	public final String PAYMENT_CAPITA_PER_HEAD="PER_HEAD" ;
	public final String PAYMENT_CAPITA_PER_SQFT="PER_SQFT" ;
	public final String PAYMENT_TYPE_MANDATORY="MANDATORY" ;
	public final String PAYMENT_TYPE_OPTIONAL="OPTIONAL" ;
	
	public final String DUE_STATUS_OVERDUE="OVERDUE" ;
	public final String DUE_STATUS_ACTIVE="ACTIVE" ;
	public final String FLAT_AREA_ALL="All" ;


}
