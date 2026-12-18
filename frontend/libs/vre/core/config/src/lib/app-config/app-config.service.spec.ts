import { TestBed } from '@angular/core/testing';
import { UpdateRetryStatusService } from '@dasch-swiss/vre/ui/notification';
import { AppConfig } from './app-config';
import { AppConfigService } from './app-config.service';
import { AppConfigToken } from './dsp-api-tokens';

describe('AppConfigService with dev config', () => {
  let service: AppConfigService;

  const devConfig = {
    dspRelease: '2022.01.01',
    apiProtocol: 'http',
    apiHost: '0.0.0.0',
    apiPort: 3333,
    apiPath: 'mypath',
    iiifProtocol: 'http',
    iiifHost: '0.0.0.0',
    iiifPort: 1024,
    iiifPath: 'mypath',
    ingestUrl: 'http://0.0.0.0:3333/ingest',
    jsonWebToken: 'mytoken',
    logErrors: true,
    geonameToken: 'geoname_token',
    iriBase: 'http://rdfh.ch',
    instrumentation: {
      environment: 'dev-server',
      rollbar: {
        enabled: false,
      },
      faro: {
        enabled: false,
        collectorUrl: 'http://localhost:12345/collect',
        appName: 'dsp-app',
        sessionTracking: {
          enabled: true,
          persistent: true,
          samplingRate: 1.0,
        },
        console: {
          enabled: true,
          disabledLevels: [],
        },
        tracingCorsUrls: [],
      },
    },
    featureFlags: {
      allowEraseProjects: true,
    },
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AppConfigToken,
          useValue: devConfig,
        },
      ],
    });
    service = TestBed.inject(AppConfigService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should process the fully specified config (dev mode)', async () => {
    expect(service.dspConfig.environment).toEqual('dev-server');
    expect(service.dspConfig.color).toEqual('accent');
    expect(service.dspConfig.production).toEqual(false);
    expect(service.dspApiConfig.apiProtocol).toEqual('http');
    expect(service.dspApiConfig.apiHost).toEqual('0.0.0.0');
    expect(service.dspApiConfig.apiPort).toEqual(3333);
    expect(service.dspApiConfig.apiPath).toEqual('mypath');
    expect(service.dspIiifConfig.iiifProtocol).toEqual('http');
    expect(service.dspIiifConfig.iiifHost).toEqual('0.0.0.0');
    expect(service.dspIiifConfig.iiifPort).toEqual(1024);
    expect(service.dspIiifConfig.iiifPath).toEqual('mypath');
    expect(service.dspApiConfig.jsonWebToken).toEqual('mytoken');
    expect(service.dspApiConfig.logErrors).toEqual(true);
    expect(service.dspAppConfig.geonameToken).toEqual('geoname_token');
    expect(service.dspAppConfig.iriBase).toEqual('http://rdfh.ch');
    expect(service.dspInstrumentationConfig.environment).toEqual('dev-server');
    expect(service.dspInstrumentationConfig.rollbar.enabled).toEqual(false);
    expect(service.dspInstrumentationConfig.rollbar.accessToken).toBeUndefined();
    expect(service.dspFeatureFlagsConfig.allowEraseProjects).toEqual(true);
    expect(service.dspFeatureFlagsConfig.allowEduIdLogin).toEqual(false);
  });

  it('should turn on the dsp-js retry policy and report resent requests', () => {
    const retryStatus = TestBed.inject(UpdateRetryStatusService);
    const options = service.dspApiConfig.options;

    expect(options.retryPolicy).toBe(true);
    options.onRetryStart?.();
    expect(retryStatus.activeRetries()).toBe(1);
    options.onRetryEnd?.();
    expect(retryStatus.activeRetries()).toBe(0);
  });
});

describe('AppConfigService with prod config', () => {
  let service: AppConfigService;

  const prodConfig: AppConfig = {
    dspRelease: '2023.04.02',
    apiProtocol: 'https',
    apiHost: '0.0.0.0',
    apiPort: 3333,
    apiPath: '',
    iiifProtocol: 'https',
    iiifHost: '0.0.0.0',
    iiifPort: 1024,
    iiifPath: '',
    ingestUrl: 'http://0.0.0.0:3333/ingest',
    jsonWebToken: 'mytoken',
    logErrors: true,
    geonameToken: 'geoname_token',
    iriBase: 'http://rdfh.ch',
    instrumentation: {
      environment: 'prod',
      rollbar: {
        enabled: true,
        accessToken: 'rollbar_token',
      },
      faro: {
        enabled: true,
        collectorUrl: 'https://faro-collector-prod-eu-west-2.grafana.net/collect/test',
        appName: 'dsp-app',
        sessionTracking: {
          enabled: true,
          persistent: true,
          samplingRate: 0.1,
        },
        console: {
          enabled: false,
          disabledLevels: ['log', 'info'],
        },
        tracingCorsUrls: [],
      },
    },
    featureFlags: {
      allowEraseProjects: true,
      allowEduIdLogin: true,
    },
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AppConfigToken,
          useValue: prodConfig,
        },
      ],
    });
    service = TestBed.inject(AppConfigService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should process the fully specified config (prod mode)', async () => {
    expect(service.dspConfig.release).toEqual('2023.04.02');
    expect(service.dspConfig.environment).toEqual('prod');
    expect(service.dspConfig.color).toEqual('primary');
    expect(service.dspConfig.production).toEqual(true);
    expect(service.dspApiConfig.apiProtocol).toEqual('https');
    expect(service.dspApiConfig.apiHost).toEqual('0.0.0.0');
    expect(service.dspApiConfig.apiPort).toEqual(3333);
    expect(service.dspApiConfig.apiPath).toEqual('');
    expect(service.dspIiifConfig.iiifProtocol).toEqual('https');
    expect(service.dspIiifConfig.iiifHost).toEqual('0.0.0.0');
    expect(service.dspIiifConfig.iiifPort).toEqual(1024);
    expect(service.dspIiifConfig.iiifPath).toEqual('');
    expect(service.dspIngestConfig.url).toEqual('http://0.0.0.0:3333/ingest');
    expect(service.dspApiConfig.jsonWebToken).toEqual('mytoken');
    expect(service.dspApiConfig.logErrors).toEqual(true);
    expect(service.dspAppConfig.geonameToken).toEqual('geoname_token');
    expect(service.dspAppConfig.iriBase).toEqual('http://rdfh.ch');
    expect(service.dspInstrumentationConfig.environment).toEqual('prod');
    expect(service.dspInstrumentationConfig.rollbar.enabled).toEqual(true);
    expect(service.dspInstrumentationConfig.rollbar.accessToken).toEqual('rollbar_token');
    expect(service.dspFeatureFlagsConfig.allowEraseProjects).toEqual(true);
    expect(service.dspFeatureFlagsConfig.allowEduIdLogin).toEqual(true);
  });

  it('should strip a trailing slash from the ingest url', () => {
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [{ provide: AppConfigToken, useValue: { ...prodConfig, ingestUrl: 'http://0.0.0.0:3333/ingest/' } }],
    });
    expect(TestBed.inject(AppConfigService).dspIngestConfig.url).toEqual('http://0.0.0.0:3333/ingest');
  });
});
