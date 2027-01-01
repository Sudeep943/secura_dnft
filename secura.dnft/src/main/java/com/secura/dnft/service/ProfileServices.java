package com.secura.dnft.service;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.secura.dnft.bean.ProfileAccountDetails;
import com.secura.dnft.dao.ApartmentRepository;
import com.secura.dnft.dao.OwnerRepository;
import com.secura.dnft.dao.ProfileRepository;
import com.secura.dnft.dao.ProfileAccountRepository;
import com.secura.dnft.dao.TenantRepository;
import com.secura.dnft.entity.ApartmentMaster;
import com.secura.dnft.entity.Owner;
import com.secura.dnft.entity.Profile;
import com.secura.dnft.entity.ProfileAccount;
import com.secura.dnft.entity.ProfileAccountId;
import com.secura.dnft.entity.Tenant;
import com.secura.dnft.generic.bean.Address;
import com.secura.dnft.generic.bean.ErrorMessage;
import com.secura.dnft.generic.bean.ErrorMessageCode;
import com.secura.dnft.generic.bean.Name;
import com.secura.dnft.generic.bean.SecuraConstants;
import com.secura.dnft.generic.bean.SuccessMessage;
import com.secura.dnft.generic.bean.SuccessMessageCode;
import com.secura.dnft.request.response.AddTenantRequest;
import com.secura.dnft.request.response.AddTenantResponse;
import com.secura.dnft.request.response.AddOwnerRequest;
import com.secura.dnft.request.response.AddOwnerResponse;
import com.secura.dnft.request.response.CreateProfileRequest;
import com.secura.dnft.request.response.CreateProfileResponse;
import com.secura.dnft.request.response.GenericHeader;
import com.secura.dnft.request.response.GetOwnerRequest;
import com.secura.dnft.request.response.GetOwnerResponse;
import com.secura.dnft.request.response.GetProfileRequest;
import com.secura.dnft.request.response.GetProfileAccountRequest;
import com.secura.dnft.request.response.GetProfileResponse;
import com.secura.dnft.request.response.GetTenantRequest;
import com.secura.dnft.request.response.GetTenantResponse;
import com.secura.dnft.request.response.ManageOwnerRequest;
import com.secura.dnft.request.response.ManageOwnerResponse;
import com.secura.dnft.request.response.ManageTenantRequest;
import com.secura.dnft.request.response.ManageTenantResponse;
import com.secura.dnft.request.response.RemoveOwnerTenantProfileRequest;
import com.secura.dnft.request.response.RemoveOwnerTenantProfileResponse;
import com.secura.dnft.request.response.SearchProfileRequest;
import com.secura.dnft.request.response.SearchProfileResponse;
import com.secura.dnft.request.response.UpdateProfileRequest;
import com.secura.dnft.request.response.UpdateProfileAccountRequest;
import com.secura.dnft.request.response.UpdateProfileResponse;
import com.secura.dnft.security.BusinessException;
import com.secura.dnft.security.LoginException;
import com.secura.dnft.validation.ProfileServiceValidation;

@Service
public class ProfileServices implements ProfileService {
	private static final Logger LOGGER = LoggerFactory.getLogger(ProfileServices.class);

	@Autowired
	GenericService genericService;

	@Autowired
	ProfileRepository profileRepository;

	@Autowired
	ProfileAccountRepository profileAccountRepository;

	@Autowired
	ApartmentRepository apartmentRepository;

	@Autowired
	OwnerRepository ownerRepository;

	@Autowired
	TenantRepository tenantRepository;

	@Autowired
	ProfileServiceValidation profileValidation;

	@Override
	@Transactional(readOnly = true)
	public ProfileAccount getProfileAccountDetails(GetProfileAccountRequest request) {
		return profileAccountRepository.findById(new ProfileAccountId(request.getProfileId(), request.getApartmentId()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile account not found"));
	}

	@Override
	@Transactional
	public ProfileAccount updateProfileAccountDetails(UpdateProfileAccountRequest request, String actor) {
		ProfileAccountId id = new ProfileAccountId(request.getProfileId(), request.getApartmentId());
		ProfileAccount account = profileAccountRepository.findById(id).orElseGet(() -> {
			ProfileAccount newAccount = new ProfileAccount();
			newAccount.setProfileId(request.getProfileId());
			newAccount.setApartmentId(request.getApartmentId());
			newAccount.setCreateBy(actor);
			return newAccount;
		});
		account.setPosition(request.getPosition());
		account.setRole(request.getRole());
		account.setJobeposition(request.getJobeposition());
		account.setFlatId(request.getFlatId());
		account.setStatus(request.getStatus());
		account.setLastUpdtBy(actor);
		return profileAccountRepository.saveAndFlush(account);
	}

	public String createProfileId() {
		StringBuffer profilId = new StringBuffer();
		SimpleDateFormat sdf = new SimpleDateFormat("ddMMHHmm");
		String currentDate = sdf.format(new Date());
		profilId.append(SecuraConstants.PROFILE_ID_PREFIX);
		profilId.append(currentDate);
		Random random = new Random();
		profilId.append(1000 + random.nextInt(9000));
		return profilId.toString();
	}

	public CreateProfileResponse createProfile(CreateProfileRequest request) {
		CreateProfileResponse response = new CreateProfileResponse();
		response.setHeader(request.getGenericHeader());
		try {
			/// validation
			boolean exits = profileValidation.validateOwnerTenantExits(request.getProfileFlatNo(),
					request.getGenericHeader().getApartmentId(), request.getProfileType());

			if (exits && null == request.getAddToExistingProfileType()) {
				throw new BusinessException(
						request.getProfileType() + " " + ErrorMessage.ERR_MESSAGE_37 + " " + request.getProfileType(),
						ErrorMessageCode.ERR_MESSAGE_37);
			}
			String profileId = createProfileId();
			List<ProfileAccountDetails> accontDetailsList = new ArrayList<>();
			ProfileAccountDetails accountDetails = new ProfileAccountDetails();
			accountDetails.setApartmentId(request.getGenericHeader().getApartmentId());
			accountDetails.setApartmentName(profileId);
			Map<String,List<String>> flatDetailsMap = new HashMap<>();
			//List<String> flatIds = new ArrayList<>();
			//flatIds.add(request.getProfileFlatNo());
			if (request.getProfileType().equals(SecuraConstants.PROFILE_TYPE_OWNER)) {
				List<String> flatIds=flatDetailsMap.get(SecuraConstants.PROFILE_TYPE_OWNER);
				if(null!=flatIds && !flatIds.isEmpty()) {
					flatIds.add(request.getProfileFlatNo());
				}
				else {
					flatIds = new ArrayList<>();
					flatIds.add(request.getProfileFlatNo());
				}
				flatDetailsMap.put(SecuraConstants.PROFILE_TYPE_OWNER, flatIds);
			}
			if (request.getProfileType().equals(SecuraConstants.PROFILE_TYPE_TENANT)) {
				List<String> flatIds=flatDetailsMap.get(SecuraConstants.PROFILE_TYPE_TENANT);
				if(null!=flatIds && !flatIds.isEmpty()) {
					flatIds.add(request.getProfileFlatNo());
				}
				else {
					flatIds = new ArrayList<>();
					flatIds.add(request.getProfileFlatNo());
				}
				flatDetailsMap.put(SecuraConstants.PROFILE_TYPE_TENANT, flatIds);
			}
			accountDetails.setFlatDetailsMap(flatDetailsMap);
			//accountDetails.setFlatId(flatIds);
			accountDetails.setPosition(request.getProfilePosition());
			//accountDetails.setProfileType(request.getProfileType());
			accountDetails.setRole("RL" + request.getGenericHeader().getApartmentId() +"1");
			accountDetails.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
			accontDetailsList.add(accountDetails);
			String name = genericService.toJson(request.getProfileName());
			String profileAccountDetailsJson = genericService.toJson(accontDetailsList);
			String primaryAddres = genericService.toJson(request.getProfilePrimaryPostalAdrss());
			String otherAddress = genericService.toJson(request.getProfileOthrAdrss());
			Profile profile = new Profile(request, profileId, profileAccountDetailsJson, primaryAddres, otherAddress);
			profile.setPrflName(name);
			profileRepository.save(profile);
			if (request.getProfileType().equals(SecuraConstants.PROFILE_TYPE_OWNER)) {
				createOwnerProfile(profileId, request.getAddToExistingProfileType(), exits,request.getProfileFlatNo(),request.getGenericHeader());
			}
			if (request.getProfileType().equals(SecuraConstants.PROFILE_TYPE_TENANT)) {
                createTenantProfile(profileId, request.getAddToExistingProfileType(), exits,request.getProfileFlatNo(),request.getGenericHeader());
			}
			response.setProfileId(profileId);
			response.setMessage(SuccessMessage.SUCC_MESSAGE_09);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_09);
		}
		catch (BusinessException be) {
			LOGGER.error("Error while creating profile for userId: {}", request.getGenericHeader().getUserId(), be);
			response.setMessage(be.getErrorMessage().toUpperCase());
			response.setMessageCode(be.getErrorMessageCode());
		}
		catch (Exception e) {
			LOGGER.error("Error while creating profile for userId: {}", request.getGenericHeader().getUserId(), e);
			response.setMessage(ErrorMessage.ERR_MESSAGE_25);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_25);
		}
		return response;
	}

	public UpdateProfileResponse updateProfile(UpdateProfileRequest request) {
		UpdateProfileResponse response = new UpdateProfileResponse();

		try {
			/// validation
			Optional<Profile> profile = profileRepository.findById(request.getProfileId());
			if (profile.isPresent()) {

				Profile existingProfile = profile.get();
				String name = genericService.toJson(request.getProfileName());
				existingProfile.setPrflName(name);
				List<ProfileAccountDetails> accountDetails = genericService.fromJson(
						profile.get().getPrflAcountDetails(), new TypeReference<List<ProfileAccountDetails>>() {
						});
				if (null != request.getProfileFlatNo()) {
					if (null == accountDetails || accountDetails.isEmpty()) {
						ProfileAccountDetails details = new ProfileAccountDetails();
						details.setApartmentId(name);
						List<String> flatIds = new ArrayList<>();
						//flatIds.add(request.getProfileFlatNo());
						Map<String,List<String>> flatDetailsMap = new HashMap<>();
						//List<String> flatIds = new ArrayList<>();
						//flatIds.add(request.getProfileFlatNo());
						if (request.getProfileType().equals(SecuraConstants.PROFILE_TYPE_OWNER)) {
							 flatIds=flatDetailsMap.get(SecuraConstants.PROFILE_TYPE_OWNER);
							if(null!=flatIds && !flatIds.isEmpty()) {
								flatIds.add(request.getProfileFlatNo());
							}
							else {
								flatIds = new ArrayList<>();
								flatIds.add(request.getProfileFlatNo());
							}
							flatDetailsMap.put(SecuraConstants.PROFILE_TYPE_OWNER, flatIds);
						}
						if (request.getProfileType().equals(SecuraConstants.PROFILE_TYPE_TENANT)) {
							flatIds=flatDetailsMap.get(SecuraConstants.PROFILE_TYPE_TENANT);
							if(null!=flatIds && !flatIds.isEmpty()) {
								flatIds.add(request.getProfileFlatNo());
							}
							else {
								flatIds = new ArrayList<>();
								flatIds.add(request.getProfileFlatNo());
							}
							flatDetailsMap.put(SecuraConstants.PROFILE_TYPE_TENANT, flatIds);
						}
						details.setFlatDetailsMap(flatDetailsMap);
						details.setPosition(request.getProfilePosition());
						//details.setProfileType(request.getProfileType());
						details.setRole(request.getRole());
						details.setStatus(request.getProfileStatus());
						accountDetails.add(details);
						existingProfile.setPrflAcountDetails(genericService.toJson(accountDetails));
					} else {
						Optional<ProfileAccountDetails> details = accountDetails.stream()
								.filter(ac -> ac.getApartmentId().equals(request.getHeader().getApartmentId()))
								.findFirst();
						if (details.isPresent()) {
							details.get().setPosition(request.getProfilePosition());
							//details.get().setProfileType(request.getProfileType());
							details.get().setRole(request.getRole());
						}
					}

				}
				existingProfile.setPrflPhoneNo(request.getContact().getMobileNumber());
				existingProfile.setPrflEmailAdrss(request.getContact().getEmailId());
				existingProfile.setPrflOthrAdrss(genericService.toJson(request.getProfileOthrAdrss()));
				existingProfile.setPrflPrimaryPostalAdrss((genericService.toJson(request.getPrimaryPostalAddress())));
				existingProfile.setProfile_pic(request.getProfilePic());
				existingProfile.setLst_updt_usrId(request.getHeader().getUserId());
				profileRepository.save(existingProfile);
				response.setMessage(SuccessMessage.SUCC_MESSAGE_10);
				response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_10);
				response = new UpdateProfileResponse(request);
			}

			response.setMessage(SuccessMessage.SUCC_MESSAGE_10);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_10);
			response = new UpdateProfileResponse(request);
			response.setHeader(request.getHeader());
		} catch (Exception e) {
			LOGGER.error("Error while updating profileId: {}", request.getProfileId(), e);
			response.setProfileId(request.getProfileId());
			response.setMessage(ErrorMessage.ERR_MESSAGE_26);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_26);
		}
		return response;
	}

	public GetProfileResponse getProfileDetail(GetProfileRequest request) {
		GetProfileResponse getProfileResponse = new GetProfileResponse();

		try {
			//Optional<Profile> profile = profileRepository.findById(request.getProfileID());
			Optional<Profile> profile=Optional.of(getProfileEntity(request.getProfileID()));
			if (profile.isPresent()) {
				getProfileResponse = new GetProfileResponse(profile.get(), request.getGenericHeader());
				getProfileResponse.setPrflName(genericService.fromJson(profile.get().getPrflName(), Name.class));
				getProfileResponse
						.setPrflOthrAdrss(genericService.fromJson(profile.get().getPrflOthrAdrss(), Address.class));
				getProfileResponse.setPrimaryAddress(
						genericService.fromJson(profile.get().getPrflPrimaryPostalAdrss(), Address.class));
				getProfileResponse.setMessage(SuccessMessage.SUCC_MESSAGE_11);
				getProfileResponse.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_11);
				Optional<ApartmentMaster> apartmentMaster = apartmentRepository
						.findById(request.getGenericHeader().getApartmentId());
				if (apartmentMaster.isPresent()) {
					getProfileResponse.setApartmentName(apartmentMaster.get().getAprmntName());
				}

				if (null != profile.get().getCreat_usr_id()) {
					Optional<Profile> createprofile = profileRepository.findById(profile.get().getCreat_usr_id());
					if (createprofile.isPresent()) {
						StringBuffer createuserName = new StringBuffer();
						Name createuser = genericService.fromJson(createprofile.get().getPrflName(), Name.class);
						createuserName.append(createuser.getFirstName()).append(" ").append(createuser.getLastName())
								.append(" ").append("(").append(createprofile.get().getCreat_usr_id()).append(")");
						getProfileResponse.setCreatUsrName(createuserName.toString());
					}
				}
				if (null != profile.get().getLst_updt_usrId()) {
					Optional<Profile> lastUpdateprofile = profileRepository.findById(profile.get().getLst_updt_usrId());
					if (lastUpdateprofile.isPresent()) {
						StringBuffer lastUpdateprofileName = new StringBuffer();
						Name lastUpdateProfileuser = genericService.fromJson(lastUpdateprofile.get().getPrflName(),
								Name.class);
						lastUpdateprofileName.append(lastUpdateProfileuser.getFirstName()).append(" ")
								.append(lastUpdateProfileuser.getLastName()).append(" ").append("(")
								.append(lastUpdateprofile.get().getLst_updt_usrId()).append(")");
						getProfileResponse.setLstUpdtUsrName(lastUpdateprofileName.toString());
					}
				}

			} else {
				getProfileResponse.setMessage(ErrorMessage.ERR_MESSAGE_27);
				getProfileResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_27);
			}
		} catch (Exception e) {
			LOGGER.error("Error while fetching profile detail for profileId: {}", request.getProfileID(), e);
			getProfileResponse.setMessage(ErrorMessage.ERR_MESSAGE_28);
			getProfileResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_28);
		}
		getProfileResponse.setGenericHeader(request.getGenericHeader());
		return getProfileResponse;
	}

	public ManageTenantResponse updateTenantDetails(ManageTenantRequest request) {
		ManageTenantResponse response = new ManageTenantResponse();
		response.setHeader(request.getHeader());
		Optional<Tenant> tenantOptional = tenantRepository.findByTenantIdAndFlatNoAndAprmt_id(request.getTenantId(),
				request.getFlatId(), request.getHeader().getApartmentId());
		if (tenantOptional.isPresent()) {
			Tenant tenant = tenantOptional.get();
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
			if (null != request.getEndDate()) {
				String formatted = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((request.getEndDate()));
				tenant.setEndDate(LocalDateTime.parse(formatted, formatter));
				tenant.setStatus(SecuraConstants.PROFILE_STATUS_INACTIVE);
			}
			if (null != request.getStartDate()) {
				String formatted = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((request.getStartDate()));
				tenant.setStartDate(LocalDateTime.parse(formatted, formatter));
			}
			tenant.setStatus(request.getStatus());
			tenant.setVerified(request.isVerified());
			String douments = genericService.toJson(request.getListOfDocuments());
			tenant.setDocument(douments);
			tenant.setLstUpdtUsrId(request.getHeader().getUserId());
			tenantRepository.save(tenant);
			response.setMessage(SuccessMessage.SUCC_MESSAGE_16);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_16);
		} else {
			response.setMessage(ErrorMessage.ERR_MESSAGE_36);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_36);
		}
		return response;
	}

	public ManageOwnerResponse updateOwnerDetails(ManageOwnerRequest request) {
		ManageOwnerResponse response = new ManageOwnerResponse();
		response.setHeader(request.getHeader());
		Optional<Owner> ownerOptional = ownerRepository.findByOwnerIdAndFlatNoAndAprmt_id(request.getOwnerId(),
				request.getFlatId(), request.getHeader().getApartmentId());
		if (ownerOptional.isPresent()) {
			Owner owner = ownerOptional.get();
			DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
			SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			if (null != request.getEndDate()) {
				String formatted = dateFormatter.format((request.getEndDate()));
				owner.setEndDate(LocalDateTime.parse(formatted, formatter));
			}
			if (null != request.getStartDate()) {
				String formatted = dateFormatter.format((request.getStartDate()));
				owner.setStartDate(LocalDateTime.parse(formatted, formatter));
			}
			owner.setStatus(request.getStatus());
			String documents = genericService.toJson(request.getListOfDocuments());
			owner.setDocument(documents);
			owner.setLstUpdtUsrId(request.getHeader().getUserId());
			ownerRepository.save(owner);
			response.setMessage(SuccessMessage.SUCC_MESSAGE_16);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_16);
		} else {
			response.setMessage(ErrorMessage.ERR_MESSAGE_36);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_36);
		}
		return response;
	}

	public GetTenantResponse getTenant(GetTenantRequest request) {
		GetTenantResponse getTenantResponse = new GetTenantResponse();
		getTenantResponse.setGenericHeader(request.getGenericHeader());
		Tenant currentTenantData = profileValidation.getCurrentFlatTenant(request.getGenericHeader().getApartmentId(),
				request.getFlatId());
		getTenantResponse.setTenant(currentTenantData);
		if (currentTenantData != null) {
			List<String> tenantProfiles = genericService.fromJson(currentTenantData.getPrflId(),
					new TypeReference<List<String>>() {
					});

			List<Optional<Profile>> profileList = tenantProfiles.stream().map(prfl -> profileRepository.findById(prfl))
					.collect(Collectors.toList());
			getTenantResponse.setProfile(profileList.stream().filter(prfl -> prfl.isPresent()).map(prfl -> prfl.get())
					.collect(Collectors.toList()));

			if (getTenantResponse.getProfile().size() > 0) {
				getTenantResponse.setMessage(SuccessMessage.SUCC_MESSAGE_15);
				getTenantResponse.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_15);
			} else {
				getTenantResponse.setMessage(ErrorMessage.ERR_MESSAGE_35);
				getTenantResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_35);
			}
		} else {
			getTenantResponse.setMessage(ErrorMessage.ERR_MESSAGE_35);
			getTenantResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_35);
		}
		return getTenantResponse;
	}

	public GetOwnerResponse getOwner(GetOwnerRequest request) {
		GetOwnerResponse getOwnerResponse = new GetOwnerResponse();
		getOwnerResponse.setGenericHeader(request.getGenericHeader());
		Owner currentOwnerData = profileValidation.getCurrentFlatOwner(request.getGenericHeader().getApartmentId(),
				request.getFlatId());
		getOwnerResponse.setOwner(currentOwnerData);
		if (currentOwnerData != null) {
			List<String> ownerProfiles = genericService.fromJson(currentOwnerData.getPrflId(),
					new TypeReference<List<String>>() {
					});

			getOwnerResponse.setProfile(ownerProfiles.stream().map(profileRepository::findById).flatMap(Optional::stream)
					.collect(Collectors.toList()));

			if (getOwnerResponse.getProfile().size() > 0) {
				getOwnerResponse.setMessage(SuccessMessage.SUCC_MESSAGE_15);
				getOwnerResponse.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_15);
			} else {
				getOwnerResponse.setMessage(ErrorMessage.ERR_MESSAGE_35);
				getOwnerResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_35);
			}
		} else {
			getOwnerResponse.setMessage(ErrorMessage.ERR_MESSAGE_35);
			getOwnerResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_35);
		}
		return getOwnerResponse;
	}



	public String createOwnerProfile(String profileID, String addtoExistingProfile, boolean profileExits,String flatId,GenericHeader header) throws BusinessException {
		String ownerId = null;
		if(profileExits) {
			String apartmentId = header != null ? header.getApartmentId() : null;
			List<Owner> ownerList = apartmentId != null
					? ownerRepository.findByAprmt_idAndFlatNo(apartmentId, flatId)
					: ownerRepository.findByFlatNo(flatId);
			Optional<Owner> currentOwner =ownerList.stream().filter(ow->ow.getEndDate()==null).findFirst();
			if(addtoExistingProfile.equals("Y")) {
				if(currentOwner.isPresent()) {
					List<String> ownerProfiles = genericService.fromJson(currentOwner.get().getPrflId(),
							new TypeReference<List<String>>() {
							});
					if(ownerProfiles.contains(profileID)) {
						throw new BusinessException(ErrorMessage.ERR_MESSAGE_39, ErrorMessageCode.ERR_MESSAGE_39);
					}
					ownerProfiles.add(profileID);
					currentOwner.get().setPrflId(genericService.toJson(ownerProfiles));
					ownerRepository.save(currentOwner.get());
					return currentOwner.get().getOwnerId();
				}
				
			}
			else {
				currentOwner.get().setEndDate(LocalDateTime.now(ZoneId.of("Asia/Kolkata")));
				currentOwner.get().setStatus(SecuraConstants.PROFILE_STATUS_INACTIVE);
				Owner owner = new Owner();
				owner.setOwnerId(createOwnertenantId(flatId,SecuraConstants.PROFILE_TYPE_OWNER));
				owner.setAprmt_id(header.getApartmentId());
				owner.setCreatUsrId(header.getUserId());
				owner.setFlatNo(flatId);
				List<String> profileIds = new ArrayList<>();
				profileIds.add(profileID);
				owner.setPrflId(genericService.toJson(profileIds));
				owner.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
				ownerRepository.save(owner);
				return owner.getOwnerId();
			}
			
		}
		else {
			Owner owner = new Owner();
			owner.setOwnerId(createOwnertenantId(flatId,SecuraConstants.PROFILE_TYPE_OWNER));
			owner.setAprmt_id(header.getApartmentId());
			owner.setCreatUsrId(header.getUserId());
			owner.setFlatNo(flatId);
			List<String> profileIds = new ArrayList<>();
			profileIds.add(profileID);
			owner.setPrflId(genericService.toJson(profileIds));
			owner.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
			ownerRepository.save(owner);
			return owner.getOwnerId();
		}
		
		return ownerId;
	}
	
	public String createTenantProfile(String profileID, String addtoExistingProfile, boolean profileExits,String flatId,GenericHeader header) throws BusinessException {
		String tenantId = null;
		if(profileExits) {
			String apartmentId = header != null ? header.getApartmentId() : null;
			List<Tenant> tenantList = apartmentId != null
					? tenantRepository.findByAprmt_idAndFlatNo(apartmentId, flatId)
					: tenantRepository.findByFlatNo(flatId);
			Optional<Tenant> currentTenant =tenantList.stream().filter(ow->ow.getEndDate()==null).findFirst();
			if(null!=addtoExistingProfile && addtoExistingProfile.equals("Y")) {
				if(currentTenant.isPresent()) {
					List<String> tenantrProfiles = genericService.fromJson(currentTenant.get().getPrflId(),
							new TypeReference<List<String>>() {
							});
					if(tenantrProfiles.contains(profileID)) {
						throw new BusinessException(ErrorMessage.ERR_MESSAGE_39, ErrorMessageCode.ERR_MESSAGE_39);
					}
					tenantrProfiles.add(profileID);
					currentTenant.get().setPrflId(genericService.toJson(tenantrProfiles));
					tenantRepository.save(currentTenant.get());
					return currentTenant.get().getTenantId(); 
				}
				
			}
			else if(null!=addtoExistingProfile && addtoExistingProfile.equals("N")) {
				currentTenant.get().setEndDate(LocalDateTime.now(ZoneId.of("Asia/Kolkata")));
				currentTenant.get().setStatus(SecuraConstants.PROFILE_STATUS_INACTIVE);
				Tenant tenant = new Tenant();
				tenant.setTenantId(createOwnertenantId(flatId,SecuraConstants.PROFILE_TYPE_TENANT));
				tenant.setAprmt_id(header.getApartmentId());
				tenant.setCreatUsrId(header.getUserId());
				tenant.setFlatNo(flatId);
				List<String> profileIds = new ArrayList<>();
				profileIds.add(profileID);
				tenant.setPrflId(genericService.toJson(profileIds));
				tenant.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
				tenantRepository.save(tenant);
				return tenant.getTenantId();
			}
			else {
				throw new BusinessException(ErrorMessage.ERR_MESSAGE_38, ErrorMessageCode.ERR_MESSAGE_38);
			}
			
		}
		else {
			Tenant tenant = new Tenant();
			tenant.setTenantId(createOwnertenantId(flatId,SecuraConstants.PROFILE_TYPE_TENANT));
			tenant.setAprmt_id(header.getApartmentId());
			tenant.setCreatUsrId(header.getUserId());
			tenant.setFlatNo(flatId);
			List<String> profileIds = new ArrayList<>();
			profileIds.add(profileID);
			tenant.setPrflId(genericService.toJson(profileIds));
			tenant.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
			tenantRepository.save(tenant);
			return tenant.getTenantId();
		}
		
		return tenantId;
	}

	public String createOwnertenantId(String flatID,String type) {
		StringBuilder id= new StringBuilder();
		id.append(type);
		id.append(flatID);
		Random ran = new Random();
		id.append(ran.nextInt());
		return id.toString();
	}
	
	public List<SearchProfileResponse> searchProfile(SearchProfileRequest request) {
		List<SearchProfileResponse> responseList= new ArrayList<>();
		List<Profile> profiles=profileRepository.searchProfiles(request.getInputKey(), request.getGenericHeader().getApartmentId());
		if(null!=profiles && !profiles.isEmpty()) {
			responseList=profiles.stream().map(rs->{SearchProfileResponse profileResponse= new SearchProfileResponse();
			profileResponse.setProfileId(rs.getPrflId());
			StringBuilder dispalyName= new StringBuilder();
			Name name=genericService.fromJson(rs.getPrflName(), Name.class);
			//dispalyName.append(name.getFirstName()).append(" ").append(name.getMiddleName()).append(" ").append(name.getLastName()).append(" (").append(rs.getPrflId()).append(")");
			profileResponse.setDisplayName(name.toStringWithProfileID(rs.getPrflId(), name, profileRepository, genericService));
			profileResponse.setProfilePic(rs.getProfile_pic());
			return profileResponse;
			}).collect(Collectors.toList());
		}
		return responseList;
	}
	
	public AddTenantResponse addTenant(AddTenantRequest request) throws Exception {
		AddTenantResponse response = new AddTenantResponse();
		response.setHeader(request.getHeader());
		boolean profileExits = profileValidation.validateOwnerTenantExits(request.getFlatId(),
				request.getHeader().getApartmentId(), SecuraConstants.PROFILE_TYPE_TENANT);
		String tenantId;
		try {
			tenantId = createTenantProfile(request.getProfileId(), request.getAddtoExisting(), profileExits,request.getFlatId(),request.getHeader());
			updateProfileDeatails(request.getProfileId(), request.getHeader().getApartmentId(),request.getFlatId(), SecuraConstants.ADD_TENANT);

			if(null!=tenantId) {
				response.setMessage(SuccessMessage.SUCC_MESSAGE_16);
				response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_16);
				response.setTenantId(tenantId);
			}
		} catch (BusinessException e) {
			response.setMessage( e.getErrorMessage());
			response.setMessageCode( e.getErrorMessageCode());
		}
		
		return response;
	}

	public AddOwnerResponse addOwner(AddOwnerRequest request) throws Exception {
		AddOwnerResponse response = new AddOwnerResponse();
		response.setHeader(request.getHeader());
		boolean profileExits = profileValidation.validateOwnerTenantExits(request.getFlatId(),
				request.getHeader().getApartmentId(), SecuraConstants.PROFILE_TYPE_OWNER);
		String ownerId;
		try {
			ownerId = createOwnerProfile(request.getProfileId(), request.getAddtoExisting(), profileExits, request.getFlatId(), request.getHeader());
			updateProfileDeatails(request.getProfileId(), request.getHeader().getApartmentId(),request.getFlatId(), SecuraConstants.ADD_OWNER);
			
			if(null!=ownerId) {
				response.setMessage(SuccessMessage.SUCC_MESSAGE_17);
				response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_17);
				response.setOwnerId(ownerId);
			}
		} catch (BusinessException e) {
			response.setMessage( e.getErrorMessage());
			response.setMessageCode( e.getErrorMessageCode());
		}
		
		return response;
	}
	
	
	private void updateProfileDeatails(String profileId, String apartmentId, String flatId, String operation) throws Exception {
		Optional<Profile> profiles = profileRepository.findById(profileId);
		if(profiles.isPresent()) {
			Profile prfl = profiles.get();
			List<ProfileAccountDetails> accountDetailsList = genericService.fromJson(prfl.getPrflAcountDetails(),
					new TypeReference<List<ProfileAccountDetails>>() {
					});
			for(ProfileAccountDetails accountDetail: accountDetailsList) {
			if(accountDetail.getApartmentId().equals(apartmentId)) {
				if(operation.equals(SecuraConstants.ADD_OWNER) && null!=accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_OWNER) &&  !accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_OWNER).contains(flatId)) {
					accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_OWNER).add(flatId);
				}
				if(operation.equals(SecuraConstants.ADD_TENANT)) {
					if(null!=accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT) && !accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT).contains(flatId)) {
						accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT).add(flatId);
					}
					else if(null==accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT)) {
						List<String> flatList = new ArrayList<>();
						flatList.add(flatId);
						accountDetail.getFlatDetailsMap().put(SecuraConstants.PROFILE_TYPE_TENANT, flatList);
					}
				}
				if(operation.equals(SecuraConstants.REMOVE_OWNER) && null!=accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_OWNER) && accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_OWNER).contains(flatId)) {
					accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_OWNER).remove(flatId);
				}
				if(operation.equals(SecuraConstants.REMOVE_TENANT) && null!=accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT) && accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT).contains(flatId)) {
					accountDetail.getFlatDetailsMap().get(SecuraConstants.PROFILE_TYPE_TENANT).remove(flatId);
				}
				break;
			}
			
			}
			prfl.setPrflAcountDetails(genericService.toJson(accountDetailsList));
			profileRepository.save(prfl);
			
		}
		else {
				throw new Exception();
		}

		
	}
	public RemoveOwnerTenantProfileResponse removeProfileFromOwnerTenant(RemoveOwnerTenantProfileRequest request) {
		RemoveOwnerTenantProfileResponse response = new RemoveOwnerTenantProfileResponse();
		response.setHeader(request.getHeader());
		try {
			if (SecuraConstants.PROFILE_TYPE_OWNER.equals(request.getProfileType())) {
				removeOwnerProfile(request);
				updateProfileDeatails(request.getId(), request.getHeader().getApartmentId(),request.getFlatId(), SecuraConstants.REMOVE_OWNER);
			} else if (SecuraConstants.PROFILE_TYPE_TENANT.equals(request.getProfileType())) {
				removeTenantProfile(request);
				updateProfileDeatails(request.getId(), request.getHeader().getApartmentId(),request.getFlatId(), SecuraConstants.REMOVE_TENANT);

			} else {
				throw new BusinessException(ErrorMessage.ERR_MESSAGE_33, ErrorMessageCode.ERR_MESSAGE_33);
			}
			response.setMessage(SuccessMessage.SUCC_MESSAGE_18);
			response.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_18);
		} catch (BusinessException be) {
			response.setMessage(be.getErrorMessage());
			response.setMessageCode(be.getErrorMessageCode());
		} catch (Exception e) {
			LOGGER.error("Error while removing profile from owner/tenant id: {}", request.getId(), e);
			response.setMessage(ErrorMessage.ERR_MESSAGE_33);
			response.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}
		return response;
	}
	
	private void removeOwnerProfile(RemoveOwnerTenantProfileRequest request) throws BusinessException {
		List<Owner> owners = ownerRepository.findByAprmt_idAndFlatNo(request.getHeader().getApartmentId(),
				request.getFlatId());
		Optional<Owner> currentOwnerOptional = owners.stream().filter(ow -> ow.getEndDate() == null).findFirst();
		if (currentOwnerOptional.isEmpty()) {
			return;
		}
		Owner currentOwner = currentOwnerOptional.get();
		List<String> ownerProfiles = genericService.fromJson(currentOwner.getPrflId(), new TypeReference<List<String>>() {
		});
		if (ownerProfiles == null || ownerProfiles.isEmpty() || ownerProfiles.size() <= 1) {
			throw new BusinessException("Atleast One Owner Required.", ErrorMessageCode.ERR_MESSAGE_38);
		}
		List<String> updatedProfiles = ownerProfiles.stream().filter(prfl -> !prfl.equals(request.getId()))
				.collect(Collectors.toList());
		if (updatedProfiles.size() == ownerProfiles.size()) {
			return;
		}
		currentOwner.setStatus(SecuraConstants.PROFILE_STATUS_INACTIVE);
		currentOwner.setEndDate(LocalDateTime.now(ZoneId.of("Asia/Kolkata")));
		currentOwner.setLstUpdtUsrId(request.getHeader().getUserId());
		ownerRepository.save(currentOwner);
		Owner newOwner = new Owner();
		newOwner.setOwnerId(createOwnertenantId(request.getFlatId(), SecuraConstants.PROFILE_TYPE_OWNER));
		newOwner.setAprmt_id(request.getHeader().getApartmentId());
		newOwner.setCreatUsrId(request.getHeader().getUserId());
		newOwner.setFlatNo(request.getFlatId());
		newOwner.setPrflId(genericService.toJson(updatedProfiles));
		newOwner.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
		ownerRepository.save(newOwner);
	}
	
	private void removeTenantProfile(RemoveOwnerTenantProfileRequest request) {
		List<Tenant> tenants = tenantRepository.findByAprmt_idAndFlatNo(request.getHeader().getApartmentId(),
				request.getFlatId());
		Optional<Tenant> currentTenantOptional = tenants.stream().filter(tn -> tn.getEndDate() == null).findFirst();
		if (currentTenantOptional.isEmpty()) {
			return;
		}
		Tenant currentTenant = currentTenantOptional.get();
		List<String> tenantProfiles = genericService.fromJson(currentTenant.getPrflId(),
				new TypeReference<List<String>>() {
				});
		if (tenantProfiles == null || tenantProfiles.isEmpty()) {
			return;
		}
		List<String> updatedProfiles = tenantProfiles.stream().filter(prfl -> !prfl.equals(request.getId()))
				.collect(Collectors.toList());
        if(updatedProfiles.size()==0) {
        	currentTenant.setStatus(SecuraConstants.PROFILE_STATUS_INACTIVE);
    		currentTenant.setEndDate(LocalDateTime.now(ZoneId.of("Asia/Kolkata")));
    		currentTenant.setLstUpdtUsrId(request.getHeader().getUserId());
    		tenantRepository.save(currentTenant);
    		return;
		}
		if (updatedProfiles.size() == tenantProfiles.size()) {
			return;
		}
		currentTenant.setStatus(SecuraConstants.PROFILE_STATUS_INACTIVE);
		currentTenant.setEndDate(LocalDateTime.now(ZoneId.of("Asia/Kolkata")));
		currentTenant.setLstUpdtUsrId(request.getHeader().getUserId());
		tenantRepository.save(currentTenant);
		Tenant newTenant = new Tenant();
		newTenant.setTenantId(createOwnertenantId(request.getFlatId(), SecuraConstants.PROFILE_TYPE_TENANT));
		newTenant.setAprmt_id(request.getHeader().getApartmentId());
		newTenant.setCreatUsrId(request.getHeader().getUserId());
		newTenant.setFlatNo(request.getFlatId());
		newTenant.setPrflId(genericService.toJson(updatedProfiles));
		newTenant.setStatus(SecuraConstants.PROFILE_STATUS_ACTIVE);
		tenantRepository.save(newTenant);
	}
	
	public Profile getProfileEntity(String id) throws BusinessException {
		Optional<Profile> profile = java.util.Optional.empty();
		Optional<Profile> prfl = profileRepository.findById(id);
		if (prfl.isEmpty()) {
			List<Profile> profileByphoneList=profileRepository.findByPrflPhoneNo(id);
			if(null!=profileByphoneList && !profileByphoneList.isEmpty()) {
				Profile profileByphone=profileByphoneList.get(0);
				profile = Optional.ofNullable(profileByphone);
				}
			else {
					throw new BusinessException(ErrorMessage.ERR_MESSAGE_55, ErrorMessageCode.ERR_MESSAGE_55);
			}
			
		} else {
			profile = prfl;
		}
		return profile.get();
		
	}
}
