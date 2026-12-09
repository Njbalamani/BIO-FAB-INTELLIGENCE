export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserDto {
  id: number;
  username: string;
  email: string;
  fullName?: string;
  department?: string;
  phone?: string;
  enabled: boolean;
  roles: string[];
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserDto;
}

export type FacilityStatus = 'ACTIVE' | 'INACTIVE' | 'MAINTENANCE' | 'DECOMMISSIONED';
export interface Facility {
  id: number;
  code: string;
  name: string;
  location?: string;
  country?: string;
  status: FacilityStatus;
  productionCapacityLiters?: number;
  contactEmail?: string;
  description?: string;
  createdAt?: string;
  updatedAt?: string;
}

export type ProductionLineStatus = 'RUNNING' | 'IDLE' | 'MAINTENANCE' | 'STOPPED';
export interface ProductionLine {
  id: number;
  code: string;
  name: string;
  facility?: { id: number; name?: string } | number;
  facilityId?: number;
  status: ProductionLineStatus;
  capacityUnitsPerDay?: number;
  description?: string;
  scheduleNotes?: string;
}

export type BioreactorStatus = 'RUNNING' | 'IDLE' | 'CLEANING' | 'MAINTENANCE' | 'FAULT' | 'OFFLINE';
export interface Bioreactor {
  id: number;
  code: string;
  name: string;
  productionLine?: { id: number } | number;
  status: BioreactorStatus;
  capacityLiters: number;
  model?: string;
  manufacturer?: string;
  installDate?: string;
  lastCalibrationDate?: string;
  totalRunHours?: number;
  serialNumber?: string;
}

export type FermentationStatus = 'PLANNED' | 'INOCULATED' | 'RUNNING' | 'HARVESTED' | 'COMPLETED' | 'ABORTED';
export interface FermentationRun {
  id: number;
  runCode: string;
  bioreactor?: { id: number } | number;
  status: FermentationStatus;
  organism?: string;
  medium?: string;
  targetProduct?: string;
  plannedDurationHours?: number;
  startTime?: string;
  endTime?: string;
  initialVolumeLiters?: number;
  notes?: string;
}

export type BatchStatus = 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED' | 'RELEASED' | 'REJECTED' | 'ON_HOLD';
export interface ProductionBatch {
  id: number;
  batchCode: string;
  fermentationRun?: { id: number } | number;
  productionLine?: { id: number } | number;
  status: BatchStatus;
  productName?: string;
  plannedQuantity?: number;
  actualQuantity?: number;
  unit?: string;
  yieldPercent?: number;
  startedAt?: string;
  completedAt?: string;
  releaseDate?: string;
  notes?: string;
}

export interface RawMaterial {
  id: number;
  materialCode: string;
  name: string;
  category?: string;
  unit: string;
  quantityOnHand: number;
  reorderLevel?: number;
  lotNumber?: string;
  supplier?: string;
  expiryDate?: string;
  storageConditions?: string;
  unitCost?: number;
}

export type ParameterType =
  | 'TEMPERATURE'
  | 'PH'
  | 'DISSOLVED_OXYGEN'
  | 'AGITATION_SPEED'
  | 'PRESSURE'
  | 'FOAM_LEVEL'
  | 'NUTRIENT_FEED_RATE';

export interface ProcessParameter {
  id: number;
  fermentationRun?: { id: number } | number;
  parameterType: ParameterType;
  label?: string;
  targetValue?: number;
  minValue?: number;
  maxValue?: number;
  unit?: string;
  controlMode?: string;
}

export interface ProcessReading {
  id: number;
  bioreactor?: { id: number } | number;
  fermentationRun?: { id: number } | number;
  parameterType: ParameterType;
  value: number;
  unit?: string;
  recordedAt: string;
  anomaly?: boolean;
  sensorTag?: string;
}

export type QualityStatus = 'PASS' | 'FAIL' | 'WARNING';
export interface QualityMeasurement {
  id: number;
  productionBatch?: { id: number } | number;
  fermentationRun?: { id: number } | number;
  parameter: string;
  measuredValue: number;
  targetValue?: number;
  lowerLimit?: number;
  upperLimit?: number;
  unit?: string;
  status: QualityStatus;
  measuredAt: string;
  measuredBy?: string;
  notes?: string;
}

export type DeviationSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type DeviationStatus = 'OPEN' | 'INVESTIGATING' | 'RESOLVED' | 'CLOSED';
export interface ProcessDeviation {
  id: number;
  deviationCode: string;
  bioreactor?: { id: number } | number;
  fermentationRun?: { id: number } | number;
  productionBatch?: { id: number } | number;
  title: string;
  description?: string;
  parameterName?: string;
  observedValue?: number;
  expectedValue?: number;
  severity: DeviationSeverity;
  status: DeviationStatus;
  detectedAt: string;
  detectedBy?: string;
  correctiveAction?: string;
  resolvedAt?: string;
  resolvedBy?: string;
}

export type EquipmentStatus = 'OPERATIONAL' | 'DEGRADED' | 'FAULT' | 'MAINTENANCE' | 'RETIRED';
export interface Equipment {
  id: number;
  assetTag: string;
  name: string;
  category?: string;
  facility?: { id: number } | number;
  bioreactor?: { id: number } | number;
  status: EquipmentStatus;
  manufacturer?: string;
  model?: string;
  serialNumber?: string;
  installDate?: string;
  healthScore?: number;
  lastMaintenanceDate?: string;
  nextMaintenanceDate?: string;
  operatingHours?: number;
}

export type MaintenanceStatus = 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'OVERDUE' | 'CANCELLED';
export type MaintenanceType = 'PREVENTIVE' | 'CORRECTIVE' | 'CALIBRATION' | 'INSPECTION';
export interface EquipmentMaintenance {
  id: number;
  equipment?: { id: number } | number;
  type: MaintenanceType;
  status: MaintenanceStatus;
  title: string;
  description?: string;
  scheduledDate: string;
  completedDate?: string;
  performedBy?: string;
  cost?: number;
  downtimeHours?: number;
}

export type SensorStatus = 'ACTIVE' | 'INACTIVE' | 'FAULT' | 'CALIBRATING';
export interface ProcessSensor {
  id: number;
  sensorTag: string;
  name: string;
  bioreactor?: { id: number } | number;
  parameterType: ParameterType;
  unit?: string;
  minValue?: number;
  maxValue?: number;
  status: SensorStatus;
  mqttTopic?: string;
}

export interface ContaminationAlert {
  id: number;
  bioreactor?: { id: number } | number;
  fermentationRun?: { id: number } | number;
  severity: DeviationSeverity;
  detectedAt: string;
  detectionMethod?: string;
  confidenceScore?: number;
  description?: string;
  acknowledged: boolean;
  acknowledgedBy?: string;
  acknowledgedAt?: string;
}

export interface AppNotification {
  id: number;
  type: string;
  title: string;
  message?: string;
  read: boolean;
  linkUrl?: string;
  severity: string;
  createdAt: string;
}

export interface NodeMetric {
  id: number;
  nodeId: string;
  hostname?: string;
  osName?: string;
  kernelVersion?: string;
  cpuPercent?: number;
  memoryPercent?: number;
  diskPercent?: number;
  loadAvg1?: number;
  loadAvg5?: number;
  uptimeSeconds?: number;
  processCount?: number;
  networkRxBytes?: number;
  networkTxBytes?: number;
  agentVersion?: string;
  recordedAt: string;
}

export interface SystemMetrics {
  osName: string;
  osVersion: string;
  availableProcessors: number;
  systemLoadAverage: number;
  jvmUptimeSeconds: number;
  heapUsedMb: number;
  heapMaxMb: number;
  processCpuLoad?: number;
  systemCpuLoad?: number;
  physicalTotalMb?: number;
  physicalFreeMb?: number;
  diskTotalGb?: number;
  diskFreeGb?: number;
  timestamp: string;
}

export interface Overview {
  facilities: number;
  productionLines: number;
  bioreactors: number;
  bioreactorsRunning: number;
  bioreactorsFault: number;
  activeFermentationRuns: number;
  batchesInProgress: number;
  batchesCompleted: number;
  batchesRejected: number;
  openDeviations: number;
  contaminationAlerts: number;
  qualityPassRate: number;
  lowStockMaterials: number;
  equipmentDegraded: number;
  anomalyReadings: number;
}

export interface Kpis {
  batchSuccessRate: number;
  qualityPassRate: number;
  meanOpenDeviationsPerBioreactor: number;
  readingsLast24h: number;
  anomalyReadings: number;
}

export interface TrendPoint {
  date: string;
  batchesStarted: number;
  batchesCompleted: number;
  batchesRejected: number;
  averageYieldPercent: number;
  totalOutput: number;
}

export interface YieldPrediction {
  id: number;
  predictedYield: number;
  predictedYieldPercent?: number;
  confidenceLower?: number;
  confidenceUpper?: number;
  modelName?: string;
  modelVersion?: string;
  explanationJson?: string;
  predictedAt: string;
  horizonHours?: number;
}
