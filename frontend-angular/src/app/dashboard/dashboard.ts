import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { FormControl } from '@angular/forms';
import { MatSlideToggleChange } from '@angular/material/slide-toggle';
import {
  BehaviorSubject,
  catchError,
  debounceTime,
  distinctUntilChanged,
  finalize,
  of,
  Subscription,
  switchMap,
} from 'rxjs';
import { ContractHistory, FlaskHealth, MLModelOption, PredictionResponse } from '../model/fraud.model';
import { Auth } from '../services/auth';
import { FraudApi } from '../services/fraud-api';
import { environment } from '../../environments/environment';

type AgentChatMessage = {
  role: 'assistant' | 'user';
  content: string;
  tools?: string[];
  isError?: boolean;
};

@Component({
  selector: 'app-dashboard',
  standalone: false,
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements OnInit, OnDestroy {
  contractControl = new FormControl('', { nonNullable: true });
  thresholdControl = new FormControl<number | null>(null);
  agentPromptControl = new FormControl('', { nonNullable: true });
  displayedColumns = ['readingDate', 'meterType', 'consumedVolume', 'consumptionIndex', 'region'];
  history: ContractHistory[] = [];
  prediction: PredictionResponse | undefined;
  flaskHealth: FlaskHealth | undefined;
  modelOptions: MLModelOption[] = [];
  selectedModels = new Set<string>();
  searchResults: string[] = [];
  errorMessage = '';
  isLoadingHistory = false;
  isPredictingSubject: BehaviorSubject<boolean> = new BehaviorSubject<boolean>(false);
  isPredicting = false;
  isCheckingHealth = false;
  isLoadingModels = false;
  isSavingThreshold = false;
  isAgentLoadingSubject = new BehaviorSubject<boolean>(false);
  agentPanelOpen = false;
  agentMessages: AgentChatMessage[] = [
    {
      role: 'assistant',
      content: 'Bonjour. Je peux consulter les réclamations, chercher les équipes, suivre les interventions et expliquer les statuts SRM-FM.',
    },
  ];
  agentQuickPrompts = [
    'Résumé des réclamations eau ouvertes',
    'Quels sont les statuts intervention ?',
    'Liste les équipes actives assainissement',
  ];

  private searchSubscription: Subscription | undefined;
  private readonly agentSessionId = `dashboard-${Date.now()}`;

  constructor(
    private fraudApi: FraudApi,
    private cdr: ChangeDetectorRef,
    public auth: Auth,
  ) {}

  ngOnInit(): void {
    this.checkFlaskHealth();
    this.loadModelOptions();
    this.searchSubscription = this.contractControl.valueChanges
      .pipe(
        debounceTime(250),
        distinctUntilChanged(),
        switchMap((value) => {
          const prefix = value.trim();
          if (prefix.length < 2) {
            return of([]);
          }

          return this.fraudApi.searchContracts(prefix, 8).pipe(
            catchError(() => of([])),
          );
        }),
      )
      .subscribe((results) => {
        this.searchResults = results;
        this.cdr.detectChanges();
      });
  }

  ngOnDestroy(): void {
    this.searchSubscription?.unsubscribe();
  }

  selectContract(contractNumber: string): void {
    this.contractControl.setValue(contractNumber);
    this.searchResults = [];
    this.loadContractHistory();
  }

  loadContractHistory(): void {
    const contractNumber = this.currentContractNumber();
    if (!contractNumber) {
      this.errorMessage = 'Enter a contract number';
      return;
    }

    this.errorMessage = '';
    this.prediction = undefined;
    this.isLoadingHistory = true;
    this.fraudApi.getContractHistory(contractNumber)
      .pipe(finalize(() => {
        this.isLoadingHistory = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (history) => this.history = history,
        error: (error) => {
          this.history = [];
          this.errorMessage = error?.error?.message ?? 'Contract history could not be loaded';
        },
      });
  }

  runPrediction(): void {
    const contractNumber = this.currentContractNumber();
    if (!contractNumber) {
      this.errorMessage = 'Enter a contract number';
      return;
    }

    this.errorMessage = '';
    this.isPredicting = true;
    this.isPredictingSubject.next(true);
    const activeModels = this.activeModelNames();
    if (activeModels.length === 0) {
      this.errorMessage = 'Select at least one prediction model';
      this.isPredicting = false;
      this.isPredictingSubject.next(false);
      return;
    }

    this.fraudApi.predictContract(contractNumber, activeModels)
      .pipe(finalize(() => {
        this.isPredicting = false;
        this.isPredictingSubject.next(false);
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (prediction) => this.prediction = prediction,
        error: (error) => {
          this.prediction = undefined;
          this.errorMessage = error?.error?.message ?? 'Prediction could not be completed';
        },
      });
  }

  checkFlaskHealth(): void {
    this.isCheckingHealth = true;
    this.fraudApi.checkFlaskHealth()
      .pipe(finalize(() => {
        this.isCheckingHealth = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (health) => {
          this.flaskHealth = health;
          this.thresholdControl.setValue(health.threshold ?? null, { emitEvent: false });
        },
        error: () => this.flaskHealth = { status: 'unavailable' },
      });
  }

  loadModelOptions(): void {
    this.isLoadingModels = true;
    this.fraudApi.getPredictionModels()
      .pipe(finalize(() => {
        this.isLoadingModels = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (models) => {
          this.modelOptions = models;
          this.selectedModels = new Set(
            models
              .filter((model) => model.active)
              .map((model) => model.modelName),
          );
        },
        error: () => {
          this.modelOptions = [];
          this.selectedModels.clear();
        },
      });
  }

  isModelSelected(modelName: string): boolean {
    return this.selectedModels.has(modelName);
  }

  toggleModel(modelName: string, event: MatSlideToggleChange): void {
    if (event.checked) {
      this.selectedModels.add(modelName);
      return;
    }

    this.selectedModels.delete(modelName);
  }

  activeModelNames(): string[] {
    return Array.from(this.selectedModels);
  }

  updateThreshold(): void {
    if (!this.auth.isAdmin()) {
      return;
    }

    const threshold = this.thresholdControl.value;
    if (threshold === null || threshold < 0 || threshold > 1) {
      this.errorMessage = 'Threshold must be between 0 and 1';
      return;
    }

    this.errorMessage = '';
    this.isSavingThreshold = true;
    this.fraudApi.updateThreshold(threshold)
      .pipe(finalize(() => {
        this.isSavingThreshold = false;
        this.cdr.detectChanges();
      }))
      .subscribe({
        next: (response) => {
          this.flaskHealth = {
            ...(this.flaskHealth ?? {}),
            status: response.status ?? this.flaskHealth?.status ?? 'ok',
            threshold: response.threshold,
          };
          this.thresholdControl.setValue(response.threshold, { emitEvent: false });
        },
        error: (error) => {
          this.errorMessage = error?.error?.message ?? 'Threshold could not be updated';
        },
      });
  }

  probabilityPercent(): string {
    if (!this.prediction) {
      return '0%';
    }

    return `${(this.prediction.probability * 100).toFixed(2)}%`;
  }

  toggleAgentPanel(): void {
    this.agentPanelOpen = !this.agentPanelOpen;
  }

  openAgentPanel(): void {
    this.agentPanelOpen = true;
  }

  closeAgentPanel(): void {
    this.agentPanelOpen = false;
  }

  sendQuickAgentMessage(message: string): void {
    if (this.isAgentLoadingSubject.value) {
      return;
    }

    this.agentPromptControl.setValue(message, { emitEvent: false });
    void this.sendAgentMessage();
  }

  async sendAgentMessage(): Promise<void> {
    const message = this.agentPromptControl.value.trim();
    if (!message || this.isAgentLoadingSubject.value) {
      return;
    }

    this.openAgentPanel();
    this.agentPromptControl.setValue('', { emitEvent: false });
    this.agentMessages = [
      ...this.agentMessages,
      {
        role: 'user',
        content: message,
      },
    ];
    this.isAgentLoadingSubject.next(true);

    try {
      const response = await fetch(`${environment.reclamationAgentHost}/api/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          message,
          sessionId: this.agentSessionId,
          context: {
            source: 'fraud-dashboard',
            currentUser: this.auth.username,
            language: 'fr',
          },
        }),
      });
      const payload = await response.json();
      if (!response.ok || !payload.ok) {
        throw new Error(payload.error || 'Agent indisponible');
      }

      this.agentMessages = [
        ...this.agentMessages,
        {
          role: 'assistant',
          content: payload.message || 'Réponse vide.',
          tools: (payload.toolCalls || []).map((call: { name: string }) => call.name),
        },
      ];
    } catch (error) {
      this.agentMessages = [
        ...this.agentMessages,
        {
          role: 'assistant',
          content: error instanceof Error ? error.message : 'Agent indisponible',
          isError: true,
        },
      ];
    } finally {
      this.isAgentLoadingSubject.next(false);
      this.cdr.detectChanges();
    }
  }

  renderAgentMarkdown(markdown: string): string {
    const lines = this.escapeHtml(markdown || '').replace(/\r\n/g, '\n').split('\n');
    const html: string[] = [];
    let paragraph: string[] = [];
    let listType: 'ol' | 'ul' | undefined;
    let inCodeBlock = false;
    let codeLines: string[] = [];

    const closeList = () => {
      if (!listType) {
        return;
      }

      html.push(`</${listType}>`);
      listType = undefined;
    };

    const flushParagraph = () => {
      if (paragraph.length === 0) {
        return;
      }

      html.push(`<p>${paragraph.map((line) => this.formatInlineMarkdown(line)).join('<br>')}</p>`);
      paragraph = [];
    };

    const openList = (type: 'ol' | 'ul') => {
      flushParagraph();
      if (listType === type) {
        return;
      }

      closeList();
      listType = type;
      html.push(`<${type}>`);
    };

    for (let index = 0; index < lines.length; index += 1) {
      const rawLine = lines[index];
      const line = rawLine.trimEnd();
      const trimmedLine = line.trim();
      const nextLine = lines[index + 1]?.trimEnd().trim() ?? '';

      if (trimmedLine.startsWith('```')) {
        if (inCodeBlock) {
          html.push(`<pre><code>${codeLines.join('\n')}</code></pre>`);
          codeLines = [];
          inCodeBlock = false;
          continue;
        }

        flushParagraph();
        closeList();
        inCodeBlock = true;
        continue;
      }

      if (inCodeBlock) {
        codeLines.push(line);
        continue;
      }

      if (!trimmedLine) {
        flushParagraph();
        closeList();
        continue;
      }

      if (this.isMarkdownTableRow(trimmedLine) && this.isMarkdownTableSeparator(nextLine)) {
        flushParagraph();
        closeList();
        const headers = this.parseMarkdownTableRow(trimmedLine);
        const rows: string[][] = [];
        index += 2;

        while (index < lines.length) {
          const tableLine = lines[index].trimEnd().trim();
          if (!this.isMarkdownTableRow(tableLine)) {
            index -= 1;
            break;
          }

          rows.push(this.parseMarkdownTableRow(tableLine));
          index += 1;
        }

        html.push(this.renderMarkdownTable(headers, rows));
        continue;
      }

      const heading = trimmedLine.match(/^(#{1,3})\s+(.+)$/);
      if (heading) {
        flushParagraph();
        closeList();
        const level = heading[1].length + 2;
        html.push(`<h${level}>${this.formatInlineMarkdown(heading[2])}</h${level}>`);
        continue;
      }

      const numbered = line.match(/^\s*\d+\.\s+(.+)$/);
      if (numbered) {
        openList('ol');
        html.push(`<li>${this.formatInlineMarkdown(numbered[1])}</li>`);
        continue;
      }

      const bullet = line.match(/^\s*[-*]\s+(.+)$/);
      if (bullet) {
        openList('ul');
        html.push(`<li>${this.formatInlineMarkdown(bullet[1])}</li>`);
        continue;
      }

      closeList();
      paragraph.push(line);
    }

    if (inCodeBlock && codeLines.length > 0) {
      html.push(`<pre><code>${codeLines.join('\n')}</code></pre>`);
    }

    flushParagraph();
    closeList();

    return html.join('');
  }

  private escapeHtml(value: string): string {
    return value
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }

  private formatInlineMarkdown(value: string): string {
    return value
      .replace(/`([^`]+)`/g, '<code>$1</code>')
      .replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
      .replace(/\*([^*]+)\*/g, '<em>$1</em>')
      .replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, '<a href="$2" target="_blank" rel="noopener noreferrer">$1</a>');
  }

  private isMarkdownTableRow(value: string): boolean {
    const row = value.trim();
    return row.includes('|') && this.parseMarkdownTableRow(row).length > 1;
  }

  private isMarkdownTableSeparator(value: string): boolean {
    const cells = this.parseMarkdownTableRow(value);
    return cells.length > 1 && cells.every((cell) => /^:?-{3,}:?$/.test(cell.trim()));
  }

  private parseMarkdownTableRow(value: string): string[] {
    return value
      .trim()
      .replace(/^\|/, '')
      .replace(/\|$/, '')
      .split('|')
      .map((cell) => cell.trim());
  }

  private renderMarkdownTable(headers: string[], rows: string[][]): string {
    const headerHtml = headers
      .map((header) => `<th>${this.formatInlineMarkdown(header)}</th>`)
      .join('');
    const bodyHtml = rows
      .map((row) => {
        const cells = headers.map((_, index) => row[index] ?? '');
        return `<tr>${cells.map((cell) => `<td>${this.formatInlineMarkdown(cell)}</td>`).join('')}</tr>`;
      })
      .join('');

    return `<div class="agent-table-wrap"><table><thead><tr>${headerHtml}</tr></thead><tbody>${bodyHtml}</tbody></table></div>`;
  }

  private currentContractNumber(): string {
    return this.contractControl.value.trim();
  }
}
