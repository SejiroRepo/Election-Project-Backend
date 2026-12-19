package com.ellectronic.voting.security.support;

public final class AdminAuthorizations {

  public static final String ELECTION_CATEGORY_CREATE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_CATEGORY_CREATE')";

  public static final String ELECTION_CATEGORY_VIEW = "hasAuthority('ELECTION_CATEGORY_VIEW')";
  public static final String ELECTION_VIEW = "hasAuthority('ELECTION_VIEW')";
  public static final String ELECTION_CREATE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_CREATE')";
  public static final String ELECTION_UPDATE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_UPDATE')";
  public static final String ELECTION_PUBLISH =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_PUBLISH')";
  public static final String ELECTION_OPEN =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_OPEN')";
  public static final String ELECTION_CLOSE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_CLOSE')";
  public static final String ELECTION_CANCEL =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_CANCEL')";
  public static final String ELECTION_POSITION_CREATE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_POSITION_CREATE')";
  public static final String ELECTION_POSITION_VIEW = "hasAuthority('ELECTION_POSITION_VIEW')";
  public static final String ELECTION_POSITION_UPDATE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_POSITION_UPDATE')";
  public static final String ELECTION_POSITION_DELETE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_POSITION_DELETE')";
  public static final String ELECTION_CANDIDATE_ASSIGN =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_CANDIDATE_ASSIGN')";
  public static final String ELECTION_CANDIDATE_VIEW = "hasAuthority('ELECTION_CANDIDATE_VIEW')";
  public static final String ELECTION_CANDIDATE_REMOVE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_CANDIDATE_REMOVE')";

  public static final String STUDENT_VIEW =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('STUDENT_VIEW')";

  public static final String STUDENT_APPROVE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('STUDENT_APPROVE')";

  public static final String STUDENT_REJECT =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('STUDENT_REJECT')";

  public static final String CONTESTANT_APPLY =
    "hasRole('STUDENT') and hasAuthority('CONTESTANT_APPLY')";

  public static final String CONTESTANT_SELF_VIEW =
    "hasRole('STUDENT') and hasAnyAuthority('CONTESTANT_APPLY', 'CONTESTANT_VIEW')";

  public static final String CONTESTANT_DASHBOARD_VIEW =
    "hasRole('CONTESTANT') and hasAuthority('CONTESTANT_VIEW') and hasAuthority('DASHBOARD_VIEW')";

  public static final String CONTESTANT_APPROVE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('CONTESTANT_APPROVE')";

  public static final String CONTESTANT_REJECT =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('CONTESTANT_REJECT')";

  public static final String STUDENT_CAST_VOTE =
    "hasRole('STUDENT') and hasAuthority('STUDENT_CAST_VOTE')";

  public static final String VOTE_CONFIRMATION_VIEW =
    "hasRole('STUDENT') and hasAuthority('VOTE_CONFIRMATION_VIEW')";
  public static final String NOTIFICATION_VIEW =
    "hasAuthority('NOTIFICATION_VIEW')";
  public static final String ANNOUNCEMENT_CREATE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ANNOUNCEMENT_CREATE')";
  public static final String ANNOUNCEMENT_VIEW =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ANNOUNCEMENT_VIEW')";
  public static final String AUDIT_LOG_VIEW =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('AUDIT_LOG_VIEW')";
  public static final String ELECTION_RESULTS_VIEW =
    "hasAuthority('ELECTION_RESULTS_VIEW')";
  public static final String ELECTION_RESULTS_VERIFY =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_RESULTS_VERIFY')";
  public static final String ELECTION_RESULTS_PUBLISH =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_RESULTS_PUBLISH')";
  public static final String ELECTION_PARTICIPATION_VIEW =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('ELECTION_PARTICIPATION_VIEW')";

  public static final String REPORTS_VIEW =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('REPORTS_VIEW')";

  public static final String SYSTEM_MANAGE =
    "hasAnyRole('ADMIN','SUPER_ADMIN') and hasAuthority('SYSTEM_MANAGE')";

  private AdminAuthorizations() {
  }
}