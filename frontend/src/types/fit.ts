export interface Repository {
  id: string;
  name: string;
  description: string | null;
  visibility: "PRIVATE" | "PUBLIC";
  createdAt: string;
}

export interface CreateRepositoryRequest {
  name: string;
  description: string;
  visibility: "PRIVATE" | "PUBLIC";
}

export interface WorkspaceResponse {
  id: string;
  repositoryId: string;
  activeBranchId: string;
  activeBranchName: string;
  updatedAt: string;
}

export interface BranchResponse {
  id: string;
  repositoryId: string;
  name: string;
  headCommitId: string | null;
  defaultBranch: boolean;
  createdAt: string;
}

export interface CheckoutResponse {
  repositoryId: string;
  previousBranchId: string;
  previousBranchName: string;
  activeBranchId: string;
  activeBranchName: string;
  restoredFileCount: number;
  message: string;
}

export interface RepositoryFile {
  id: string;
  filePath: string;
  objectHash: string;
  committedObjectHash: string | null;
  fileSize: number;
  createdAt: string;
}

export type FileStatus = "ADDED" | "MODIFIED" | "UNCHANGED";

export interface FileStatusResponse {
  fileId: string;
  filePath: string;
  currentHash: string;
  committedHash: string | null;
  status: FileStatus;
}

export interface FileUploadResponse {
  id: string;
  repositoryId: string;
  filePath: string;
  objectHash: string;
  fileSize: number;
  createdAt: string;
}

export interface StageFileRequest {
  filePath: string;
}

export interface StagingEntryResponse {
  id: string;
  repositoryId: string;
  filePath: string;
  objectHash: string;
  stagedAt: string;
}

export interface CreateCommitRequest {
  message: string;
  branchId: string;
}

export interface CommitResponse {
  id: string;
  repositoryId: string;
  message: string;
  createdAt: string;
  filesChanged: number;
}

export interface CommitFileResponse {
  id: string;
  filePath: string;
  objectHash: string;
}

export interface CommitDetailResponse {
  id: string;
  repositoryId: string;
  message: string;
  createdAt: string;
  filesChanged: number;
  files: CommitFileResponse[];
}

export interface CreateBranchRequest {
  name: string;
  startCommitId?: string | null;
}
