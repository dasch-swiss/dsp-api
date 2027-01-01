import { Injectable } from '@angular/core';
import { Params } from '@angular/router';
import { Constants } from '@dasch-swiss/dsp-js';
import { AppConfigService, DspAppConfig, RouteConstants } from '@dasch-swiss/vre/core/config';
import { DspResource } from '@dasch-swiss/vre/shared/app-common';

@Injectable({
  providedIn: 'root',
})
/**
 * Project Service is helper service to provide project related methods
 * @export
 * @class ProjectService
 */
export class ProjectService {
  constructor(private readonly _acs: AppConfigService) {}

  static IriToUuid(iri: string): string {
    if (iri) {
      const array = iri.split('/');
      return array[array.length - 1];
    }

    return '';
  }

  uuidToIri(uuid: string): string {
    const matches = uuid.match(/https?%3A%2F%2F[\w.%\-~]+%2F[\w/%\-]+/g);
    return matches && matches.length > 0
      ? decodeURIComponent(uuid)
      : ProjectService.uuidToIri(uuid, this._acs.dspAppConfig);
  }

  static uuidToIri(uuid: string, dspAppConfig: DspAppConfig): string {
    if (uuid && !uuid.startsWith(dspAppConfig.iriBase)) {
      return `${dspAppConfig.iriBase}/projects/${uuid}`;
    }

    return uuid;
  }

  static IsMemberOfProjectAdminGroup(groupsPerProject: { [key: string]: string[] }, projectIri: string): boolean {
    if (!groupsPerProject || Object.keys(groupsPerProject).length === 0) {
      return false;
    }

    const groups: { [key: string]: string[] } = {};
    Object.keys(groupsPerProject).forEach(group => {
      groups[ProjectService.IriToUuid(group)] = groupsPerProject[group];
    });

    const groupValue = groups[ProjectService.IriToUuid(projectIri)];
    return groupValue !== undefined && groupValue.indexOf(Constants.ProjectAdminGroupIRI) > -1;
  }

  static getProjectIri(params: Params, dspApiConfig: DspAppConfig, resource: DspResource | null | undefined) {
    const projectIri = params[`${RouteConstants.uuidParameter}`]
      ? params[`${RouteConstants.uuidParameter}`]
      : resource?.res.attachedToProject;
    return projectIri ? ProjectService.uuidToIri(projectIri, dspApiConfig) : undefined;
  }
}
