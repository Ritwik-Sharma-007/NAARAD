const express = require('express');
const axios = require('axios');
const router = express.Router();
const { client } = require('./apiClient');

// Demo form schema for immunization -- in a full build this would be fetched
// from GET /api/service/:id (backed by the `services` table, Phase 3.2).
const DEMO_FORM_SCHEMA = {
  fields: [
    { key: 'vaccine_name', type: 'select', options: ['BCG', 'OPV', 'Penta'] },
    { key: 'dose_number', type: 'number' },
    { key: 'next_due_date', type: 'date' },
    { key: 'remarks', type: 'voice_text' },
  ],
};

router.get('/form/:serviceId', (req, res) => {
  res.render('form', {
    serviceId: req.params.serviceId,
    beneficiaryLocalId: req.query.beneficiaryLocalId || '',
    schema: DEMO_FORM_SCHEMA,
    extraction: null,
  });
});

/** Phase 4+5: receives real captured audio, runs the full ASR -> translate -> extract chain. */
router.post('/voice-fill', async (req, res) => {
  const { audioBase64, nativeLang, employeeLang } = req.body;
  const api = client(req.session.token);

  const result = await api.post('/api/service-record/voice-to-form', {
    audioBase64,
    nativeLang: nativeLang || 'hi',
    employeeLang: employeeLang || 'en',
    formSchemaJson: JSON.stringify(DEMO_FORM_SCHEMA),
  });
  res.json(result.data);
});

router.post('/submit', async (req, res) => {
  const api = client(req.session.token);
  const resp = await api.post('/api/service-record/submit', {
    beneficiaryLocalId: req.body.beneficiaryLocalId,
    serviceId: req.body.serviceId,
    employeeId: 1, // demo; wire to real authenticated user id in production
    status: 'COMPLETED',
    data: req.body.data,
    confidence: req.body.confidence,
  });
  res.json(resp.data);
});

module.exports = router;
