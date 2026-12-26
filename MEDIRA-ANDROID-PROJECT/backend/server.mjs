import express from 'express';
import dotenv from 'dotenv';
import { GoogleGenAI, Type } from '@google/genai';

dotenv.config();

const PORT = Number(process.env.PORT || 3000);
const MODEL_NAME = process.env.GEMINI_MODEL || 'gemini-2.5-flash';

function getAiClient() {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey || apiKey === 'your_gemini_api_key_here' || apiKey === 'MY_GEMINI_API_KEY') {
    return null;
  }
  return new GoogleGenAI({ apiKey });
}

function evaluateEmergencySafety(input, language = 'fr') {
  const text = String(input || '').trim();
  const fr = language === 'fr';
  const patterns = [
    {
      category: 'cardiopulmonary_emergency',
      rule: 'RF_CARDIAC_RESPIRATORY',
      regex: /(chest pain|chest tightness|difficulty breathing|can't breathe|douleur thoracique|douleur dans la poitrine|ne peux pas respirer|du mal [àa] respirer|d[ée]tresse respiratoire)/i,
    },
    {
      category: 'neurological_stroke_seizure',
      rule: 'RF_STROKE_NEURO',
      regex: /(face drooping|slurred speech|seizure|unconscious|visage paralys[ée]|convulsions|perte de connaissance|[ée]vanouissement)/i,
    },
    {
      category: 'anaphylaxis_airway',
      rule: 'RF_ANAPHYLAXIS',
      regex: /(throat swelling|tongue swelling|anaphylaxis|gorge qui gonfle|langue qui gonfle|choc anaphylactique)/i,
    },
    {
      category: 'hemorrhage_trauma',
      rule: 'RF_HEMORRHAGE',
      regex: /(heavy bleeding|coughing up blood|vomiting blood|saignement abondant|h[ée]morragie|vomir du sang|cracher du sang)/i,
    },
    {
      category: 'mental_health_crisis',
      rule: 'RF_SELF_HARM_CRISIS',
      regex: /(kill myself|suicide|suicidal|want to die|me suicider|envie de mourir)/i,
    },
  ];

  for (const p of patterns) {
    if (p.regex.test(text)) {
      const recommendedAction = fr
        ? 'Signes d’alerte vitale détectés. Appelez immédiatement les secours (112 / 15 / 18 / 1515 / 911 selon votre pays) ou rendez-vous aux urgences les plus proches.'
        : 'Potential emergency warning signs detected. Call local emergency services immediately (112 / 15 / 999 / 911) or go to the nearest emergency department.';
      return {
        isEmergency: true,
        triggerCategory: p.category,
        matchedRule: p.rule,
        recommendedAction,
        limitationsNotice: fr
          ? 'MEDIRA fournit une orientation éducative et ne remplace jamais les urgences ni un médecin.'
          : 'MEDIRA provides health education only and never replaces emergency care or a physician.',
      };
    }
  }
  return { isEmergency: false, triggerCategory: null, matchedRule: null, recommendedAction: '', limitationsNotice: '' };
}

const app = express();
app.use(express.json({ limit: '12mb' }));

app.get('/api/health', (_req, res) => {
  res.json({
    status: 'ok',
    service: 'MEDIRA Backend',
    aiConfigured: Boolean(getAiClient()),
    timestamp: new Date().toISOString(),
  });
});

app.post('/api/medira/consult', async (req, res) => {
  const { message, language = 'fr', duration = '', severity = 'moderate', history = [], patientContext = {} } = req.body || {};
  if (!message || !String(message).trim()) {
    return res.status(400).json({ error: 'Symptom message is required.' });
  }

  const safety = evaluateEmergencySafety(message, language);
  if (safety.isEmergency) {
    return res.json({
      safety,
      result: {
        reply: safety.recommendedAction,
        followUpQuestions: [],
        possibleCauses: language === 'fr' ? 'Évaluation médicale d’urgence requise.' : 'Immediate emergency evaluation required.',
        uncertaintyNote: safety.limitationsNotice,
        recommendedNextSteps: safety.recommendedAction,
        triageLevel: 'emergency',
        emergencyWarningSigns: [safety.triggerCategory],
        consultationSummary: safety.recommendedAction,
        educationalDisclaimer: safety.limitationsNotice,
      },
    });
  }

  const ai = getAiClient();
  if (!ai) {
    return res.status(503).json({ error: 'GEMINI_API_KEY is not configured on the server.' });
  }

  const langRule = language === 'fr' ? 'Respond strictly in clear, empathetic French.' : 'Respond strictly in clear, empathetic English.';
  const transcript = (history || []).slice(-8).map((h) => `${h.role === 'user' ? 'Patient' : 'MEDIRA'}: ${h.text}`).join('\n');
  const prompt = `Patient: ${patientContext.memberName || 'Member'} | Age: ${patientContext.ageGroup || 'adult'} | Allergies: ${patientContext.allergies || 'None'} | Duration: ${duration} | Severity: ${severity}\n${transcript ? `History:\n${transcript}\n` : ''}Message: ${message}`;

  try {
    const response = await ai.models.generateContent({
      model: MODEL_NAME,
      contents: prompt,
      config: {
        systemInstruction: `You are MEDIRA, an intelligent clinical decision-support and health education assistant. ${langRule} Never diagnose definitively or prescribe medications/dosages.`,
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            reply: { type: Type.STRING },
            followUpQuestions: { type: Type.ARRAY, items: { type: Type.STRING } },
            possibleCauses: { type: Type.STRING },
            uncertaintyNote: { type: Type.STRING },
            recommendedNextSteps: { type: Type.STRING },
            triageLevel: { type: Type.STRING, enum: ['self_care', 'routine_care', 'urgent_care', 'emergency'] },
            emergencyWarningSigns: { type: Type.ARRAY, items: { type: Type.STRING } },
            consultationSummary: { type: Type.STRING },
            educationalDisclaimer: { type: Type.STRING },
          },
          required: ['reply', 'followUpQuestions', 'possibleCauses', 'uncertaintyNote', 'recommendedNextSteps', 'triageLevel', 'emergencyWarningSigns', 'consultationSummary', 'educationalDisclaimer'],
        },
      },
    });
    res.json({ safety, result: JSON.parse(response.text || '{}') });
  } catch (err) {
    res.status(500).json({ error: err instanceof Error ? err.message : 'AI service error' });
  }
});

app.post('/api/medira/analyze-media', async (req, res) => {
  const { base64Data, mimeType = 'image/jpeg', analysisType = 'lab_result', notes = '', language = 'fr' } = req.body || {};
  if (!base64Data) return res.status(400).json({ error: 'Image data is required.' });
  const ai = getAiClient();
  if (!ai) return res.status(503).json({ error: 'GEMINI_API_KEY is not configured on the server.' });

  const langRule = language === 'fr' ? 'Respond strictly in French.' : 'Respond strictly in English.';
  try {
    const response = await ai.models.generateContent({
      model: MODEL_NAME,
      contents: {
        parts: [
          { inlineData: { mimeType, data: base64Data } },
          { text: `Analyze this ${analysisType} for patient health education only (no definitive diagnosis or dosage changes). ${langRule} Notes: ${notes || 'None'}` },
        ],
      },
      config: {
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            overview: { type: Type.STRING },
            extractedFindings: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  label: { type: Type.STRING },
                  observedValue: { type: Type.STRING },
                  referenceRange: { type: Type.STRING },
                  status: { type: Type.STRING, enum: ['normal', 'attention', 'unclear', 'info'] },
                  explanation: { type: Type.STRING },
                },
                required: ['label', 'observedValue', 'referenceRange', 'status', 'explanation'],
              },
            },
            questionsForDoctor: { type: Type.ARRAY, items: { type: Type.STRING } },
            warningSigns: { type: Type.ARRAY, items: { type: Type.STRING } },
            safetyLimitation: { type: Type.STRING },
          },
          required: ['overview', 'extractedFindings', 'questionsForDoctor', 'warningSigns', 'safetyLimitation'],
        },
      },
    });
    res.json({ analysis: JSON.parse(response.text || '{}') });
  } catch (err) {
    res.status(500).json({ error: err instanceof Error ? err.message : 'Multimodal AI error' });
  }
});

app.post('/api/medira/medication-info', async (req, res) => {
  const { query, allergies = '', currentMeds = '', language = 'fr' } = req.body || {};
  if (!query) return res.status(400).json({ error: 'Medication query required.' });
  const ai = getAiClient();
  if (!ai) return res.status(503).json({ error: 'GEMINI_API_KEY is not configured on the server.' });

  try {
    const response = await ai.models.generateContent({
      model: MODEL_NAME,
      contents: `Pharmaceutical education for "${query}". Language: ${language === 'fr' ? 'French' : 'English'}. Allergies: ${allergies || 'None'}. Current meds: ${currentMeds || 'None'}.`,
      config: {
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            medicationName: { type: Type.STRING },
            pharmacologicalClass: { type: Type.STRING },
            purpose: { type: Type.STRING },
            commonPrecautions: { type: Type.ARRAY, items: { type: Type.STRING } },
            contraindications: { type: Type.ARRAY, items: { type: Type.STRING } },
            knownInteractions: { type: Type.ARRAY, items: { type: Type.STRING } },
            personalizedAlert: { type: Type.STRING },
            pharmacistNote: { type: Type.STRING },
          },
          required: ['medicationName', 'pharmacologicalClass', 'purpose', 'commonPrecautions', 'contraindications', 'knownInteractions', 'personalizedAlert', 'pharmacistNote'],
        },
      },
    });
    res.json({ info: JSON.parse(response.text || '{}') });
  } catch (err) {
    res.status(500).json({ error: err instanceof Error ? err.message : 'Medication lookup error' });
  }
});

app.post('/api/medira/nutrition', async (req, res) => {
  const { goal = 'balanced', region = 'West & Central Africa', budget = 'budget', restrictions = '', language = 'fr' } = req.body || {};
  const ai = getAiClient();
  if (!ai) return res.status(503).json({ error: 'GEMINI_API_KEY is not configured on the server.' });

  try {
    const response = await ai.models.generateContent({
      model: MODEL_NAME,
      contents: `Create a practical daily nutrition plan. Language: ${language === 'fr' ? 'French' : 'English'}. Goal: ${goal}. Region: ${region}. Budget: ${budget}. Restrictions: ${restrictions || 'None'}.`,
      config: {
        responseMimeType: 'application/json',
        responseSchema: {
          type: Type.OBJECT,
          properties: {
            hydrationTarget: { type: Type.STRING },
            nutritionSummary: { type: Type.STRING },
            meals: {
              type: Type.ARRAY,
              items: {
                type: Type.OBJECT,
                properties: {
                  mealTime: { type: Type.STRING },
                  dishName: { type: Type.STRING },
                  localIngredients: { type: Type.ARRAY, items: { type: Type.STRING } },
                  budgetTip: { type: Type.STRING },
                  benefit: { type: Type.STRING },
                },
                required: ['mealTime', 'dishName', 'localIngredients', 'budgetTip', 'benefit'],
              },
            },
            restrictionNotice: { type: Type.STRING },
          },
          required: ['hydrationTarget', 'nutritionSummary', 'meals', 'restrictionNotice'],
        },
      },
    });
    res.json({ plan: JSON.parse(response.text || '{}') });
  } catch (err) {
    res.status(500).json({ error: err instanceof Error ? err.message : 'Nutrition service error' });
  }
});

app.listen(PORT, '0.0.0.0', () => {
  console.log(`MEDIRA secure backend listening on port ${PORT}`);
});
