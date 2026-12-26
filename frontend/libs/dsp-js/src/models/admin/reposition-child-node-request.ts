import { JsonObject, JsonProperty } from 'json2typescript';

/**
 * A request to reposition a child node.
 *
 * @category Model Admin
 */
@JsonObject('RepositionChildNodeRequest')
export class RepositionChildNodeRequest {
  /**
   * The IRI of the child node's current parent node.
   */
  @JsonProperty('parentNodeIri', String)
  parentNodeIri = '';

  /**
   * The position the child node should be moved to.
   * -1 represents the end of the list.
   */
  @JsonProperty('position', Number)
  position = -1;
}
