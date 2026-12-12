export interface LoginResponse {
  data: {
    token: string;
    expiresIn: number;
    tokenType: string;
    user: {
      id: string;
      username: string;
      email: string;
      firstName: string;
      lastName: string;
      role: 'ADMIN' | 'USER';
      enabled: boolean;
    };
  };
  message: string;
  status: number;
  timestamp: string;
}