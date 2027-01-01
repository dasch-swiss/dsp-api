import { JsonObject, JsonProperty } from 'json2typescript';

/**
 * Represents a Knora user.
 *
 * @category Model Admin
 */
@JsonObject('User')
export class User {
  /**
   * The email address and login name of a user.
   */
  @JsonProperty('email', String)
  email = '';

  /**
   * The user's family name.
   */
  @JsonProperty('familyName', String)
  familyName = '';

  /**
   * The user's given name.
   */
  @JsonProperty('givenName', String)
  givenName = '';

  /**
   * The ISO 639-1 code of the user's preferred language.
   */
  @JsonProperty('lang', String)
  lang = '';

  /**
   * An encrypted credential for access
   */
  @JsonProperty('password', String, true)
  password?: string = undefined;

  /**
   * The status of the user / group / project. It is false if the entity has been deactivated (deleted).
   */
  @JsonProperty('status', Boolean)
  status = false;

  /**
   * Whether the user is a system admin. A response that shows only the public view of a user leaves it out.
   */
  @JsonProperty('systemAdmin', Boolean, true)
  systemAdmin?: boolean = undefined;

  /**
   * The username and login name of a user.
   */
  @JsonProperty('username', String)
  username = '';
}
