import type {
  BranchResponse,
  CheckoutResponse,
  CommitDetailResponse,
  CommitFileResponse,
  CommitResponse,
  CreateBranchRequest,
  CreateCommitRequest,
  CreateRepositoryRequest,
  FileStatusResponse,
  FileUploadResponse,
  Repository,
  RepositoryFile,
  StageFileRequest,
  StagingEntryResponse,
  WorkspaceResponse,
} from "../types/fit";

export type { CreateRepositoryRequest, Repository };

const configuredBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim();
const API_BASE_URL = configuredBaseUrl
  ? configuredBaseUrl.replace(/\/+$/, "")
  : "http://localhost:8082/api";

async function extractErrorMessage(response: Response): Promise<string> {
  let detail = response.statusText || "Request failed";

  try {
    const rawBody = await response.text();
    if (rawBody.trim()) {
      try {
        const parsed = JSON.parse(rawBody) as {
          message?: string;
          error?: string;
        };
        detail = parsed.message || parsed.error || rawBody;
      } catch {
        detail = rawBody;
      }
    }
  } catch {
    // Keep statusText fallback when reading error body fails
  }

  return `HTTP ${response.status}: ${detail}`;
}

export async function request<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const headers = new Headers(options.headers);
  const isFormData = options.body instanceof FormData;

  if (!isFormData && options.body !== undefined && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers,
    });
  } catch (error) {
    const message =
      error instanceof Error ? error.message : "Unable to reach the server";
    throw new Error(`Network error: ${message}`);
  }

  if (!response.ok) {
    throw new Error(await extractErrorMessage(response));
  }

  if (
    response.status === 204 ||
    response.headers.get("content-length") === "0"
  ) {
    return undefined as T;
  }

  const rawText = await response.text();
  if (!rawText.trim()) {
    return undefined as T;
  }

  try {
    return JSON.parse(rawText) as T;
  } catch {
    throw new Error(`HTTP ${response.status}: Invalid JSON response`);
  }
}

// Repositories
export async function getRepositories(): Promise<Repository[]> {
  return request<Repository[]>("/repositories", { method: "GET" });
}

export async function createRepository(
  data: CreateRepositoryRequest
): Promise<Repository> {
  return request<Repository>("/repositories", {
    method: "POST",
    body: JSON.stringify(data),
  });
}

// Workspace
export async function initializeWorkspace(
  repositoryId: string
): Promise<WorkspaceResponse> {
  return request<WorkspaceResponse>(
    `/repositories/${repositoryId}/workspace/initialize`,
    { method: "POST" }
  );
}

export async function getWorkspace(
  repositoryId: string
): Promise<WorkspaceResponse> {
  return request<WorkspaceResponse>(
    `/repositories/${repositoryId}/workspace`,
    { method: "GET" }
  );
}

// Files
export async function getRepositoryFiles(
  repositoryId: string
): Promise<RepositoryFile[]> {
  return request<RepositoryFile[]>(`/repositories/${repositoryId}/files`, {
    method: "GET",
  });
}

export async function uploadRepositoryFile(
  repositoryId: string,
  filePath: string,
  file: File
): Promise<FileUploadResponse> {
  const formData = new FormData();
  formData.append("filePath", filePath);
  formData.append("file", file);

  return request<FileUploadResponse>(`/repositories/${repositoryId}/files`, {
    method: "POST",
    body: formData,
  });
}

// File status
export async function getFileStatus(
  repositoryId: string
): Promise<FileStatusResponse[]> {
  return request<FileStatusResponse[]>(`/repositories/${repositoryId}/status`, {
    method: "GET",
  });
}

// Staging
export async function getStagedFiles(
  repositoryId: string
): Promise<StagingEntryResponse[]> {
  return request<StagingEntryResponse[]>(
    `/repositories/${repositoryId}/staging`,
    { method: "GET" }
  );
}

export async function stageFile(
  repositoryId: string,
  filePath: string
): Promise<StagingEntryResponse> {
  const body: StageFileRequest = { filePath };
  return request<StagingEntryResponse>(
    `/repositories/${repositoryId}/staging`,
    {
      method: "POST",
      body: JSON.stringify(body),
    }
  );
}

export async function unstageFile(
  repositoryId: string,
  filePath: string
): Promise<void> {
  return request<void>(
    `/repositories/${repositoryId}/staging?filePath=${encodeURIComponent(
      filePath
    )}`,
    { method: "DELETE" }
  );
}

// Commits
export async function createCommit(
  repositoryId: string,
  data: CreateCommitRequest
): Promise<CommitResponse> {
  return request<CommitResponse>(`/repositories/${repositoryId}/commits`, {
    method: "POST",
    body: JSON.stringify(data),
  });
}

export async function getCommitHistory(
  repositoryId: string
): Promise<CommitResponse[]> {
  return request<CommitResponse[]>(`/repositories/${repositoryId}/commits`, {
    method: "GET",
  });
}

export async function getCommitDetails(
  repositoryId: string,
  commitId: string
): Promise<CommitDetailResponse> {
  return request<CommitDetailResponse>(
    `/repositories/${repositoryId}/commits/${commitId}`,
    { method: "GET" }
  );
}

export async function getCommitFiles(
  repositoryId: string,
  commitId: string
): Promise<CommitFileResponse[]> {
  return request<CommitFileResponse[]>(
    `/repositories/${repositoryId}/commits/${commitId}/files`,
    { method: "GET" }
  );
}

// Branches
export async function getBranches(
  repositoryId: string
): Promise<BranchResponse[]> {
  return request<BranchResponse[]>(`/repositories/${repositoryId}/branches`, {
    method: "GET",
  });
}

export async function createBranch(
  repositoryId: string,
  data: CreateBranchRequest
): Promise<BranchResponse> {
  return request<BranchResponse>(`/repositories/${repositoryId}/branches`, {
    method: "POST",
    body: JSON.stringify(data),
  });
}

// Default branch
export async function initializeDefaultBranch(
  repositoryId: string
): Promise<BranchResponse> {
  return request<BranchResponse>(
    `/repositories/${repositoryId}/branches/default`,
    { method: "POST" }
  );
}

// Checkout
export async function checkoutBranch(
  repositoryId: string,
  branchId: string
): Promise<CheckoutResponse> {
  return request<CheckoutResponse>(
    `/repositories/${repositoryId}/workspace/checkout/${branchId}`,
    { method: "POST" }
  );
}

export async function switchBranchPreservingStagedChanges(
  repositoryId: string,
  branchId: string
): Promise<WorkspaceResponse> {
  return request<WorkspaceResponse>(
    `/repositories/${repositoryId}/workspace/switch-preserving-staged/${branchId}`,
    { method: "POST" }
  );
}
