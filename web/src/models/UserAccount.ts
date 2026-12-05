import { Role, UserProfile } from '../types';

/**
 * Abstract base class demonstrating OOP Abstraction & Encapsulation (CSD207B).
 */
export abstract class UserAccount {
  protected readonly profile: UserProfile;

  constructor(profile: UserProfile) {
    this.profile = profile;
  }

  public getUid(): string {
    return this.profile.uid;
  }

  public getFullName(): string {
    return this.profile.fullName;
  }

  public getRole(): Role {
    return this.profile.role;
  }

  public abstract getDashboardTitle(): string;
}

export class StudentAccount extends UserAccount {
  public getDashboardTitle(): string {
    return `Student Portal • ${this.profile.identifier || this.profile.email}`;
  }
}

export class AdminAccount extends UserAccount {
  public getDashboardTitle(): string {
    return `Administrator Portal • ${this.profile.departmentOrOffice || 'Campus Admin'}`;
  }
}
